package com.childcare.voice.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.childcare.voice.dto.LoginRequest;
import com.childcare.voice.dto.LoginResponse;
import com.childcare.voice.entity.User;
import com.childcare.voice.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {

    private static final Set<String> SUPPORTED_ROLES = Set.of("student", "parent", "teacher");
    private static final String TOKEN_ISSUER = "childcare-voice";
    private static final String TOKEN_PREFIX = "Bearer ";
    private static final long TOKEN_EXPIRES_SECONDS = 12L * 60L * 60L;
    private static final Algorithm JWT_ALGORITHM = Algorithm.HMAC256("childcare-voice-dev-secret-2026");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public LoginResponse login(LoginRequest loginRequest) {
        if (loginRequest == null) {
            throw new BusinessException(400, "登录参数不能为空");
        }
        String account = trimToNull(loginRequest.getUsername());
        String password = trimToNull(loginRequest.getPassword());
        String role = normalizeRole(loginRequest.getRole());

        if (!StringUtils.hasText(account) || !StringUtils.hasText(password) || !StringUtils.hasText(role)) {
            throw new BusinessException(400, "请填写角色、姓名(或用户名)和密码");
        }
        if (!SUPPORTED_ROLES.contains(role)) {
            throw new BusinessException(400, "不支持的角色: " + role);
        }

        User user = findUserByAccountAndRole(account, role);

        if (Boolean.FALSE.equals(user.getEnabled())) {
            throw new BusinessException(403, "账号已被禁用");
        }
        if (!password.equals(user.getPassword())) {
            throw new BusinessException(401, "姓名/用户名、角色或密码错误");
        }

        return buildLoginResponse(user);
    }

    @Override
    public void logout() {
        // 当前版本为无状态JWT，前端删除token即可
    }

    @Override
    public LoginResponse refreshToken() {
        User currentUser = getCurrentUser();
        return buildLoginResponse(currentUser);
    }

    @Override
    public User getCurrentUser() {
        HttpServletRequest request = currentRequest();
        String authHeader = request.getHeader("Authorization");
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(TOKEN_PREFIX)) {
            throw new BusinessException(401, "未登录或登录已过期");
        }

        String token = authHeader.substring(TOKEN_PREFIX.length()).trim();
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(401, "Token 无效");
        }

        try {
            Long userId = Long.valueOf(
                    JWT.require(JWT_ALGORITHM)
                            .withIssuer(TOKEN_ISSUER)
                            .build()
                            .verify(token)
                            .getSubject()
            );
            User user = findUserById(userId);
            if (user == null) {
                throw new BusinessException(401, "用户不存在或登录状态已失效");
            }
            return user;
        } catch (JWTVerificationException | NumberFormatException e) {
            throw new BusinessException(401, "Token 验证失败，请重新登录");
        }
    }

    private LoginResponse buildLoginResponse(User user) {
        String token = JWT.create()
                .withIssuer(TOKEN_ISSUER)
                .withSubject(String.valueOf(user.getId()))
                .withClaim("username", user.getUsername())
                .withClaim("role", user.getRole())
                .withIssuedAt(Instant.now())
                .withExpiresAt(Instant.now().plusSeconds(TOKEN_EXPIRES_SECONDS))
                .sign(JWT_ALGORITHM);

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .fullName(user.getFullName())
                .build();
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new BusinessException(500, "无法获取当前请求上下文");
        }
        return attributes.getRequest();
    }

    private String normalizeRole(String role) {
        String normalized = trimToNull(role);
        return normalized == null ? null : normalized.toLowerCase();
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private User findUserByAccountAndRole(String account, String role) {
        String sql = "SELECT id, username, password, full_name, role, enabled " +
                "FROM `user` WHERE role = ? AND (username = ? OR full_name = ?) LIMIT 1";
        try {
            List<User> users = jdbcTemplate.query(sql, (rs, rowNum) -> User.builder()
                    .id(rs.getLong("id"))
                    .username(rs.getString("username"))
                    .password(rs.getString("password"))
                    .fullName(rs.getString("full_name"))
                    .role(rs.getString("role"))
                    .enabled(rs.getObject("enabled") == null || rs.getBoolean("enabled"))
                    .build(), role, account, account);
            if (users.isEmpty()) {
                throw new BusinessException(401, "姓名/用户名、角色或密码错误");
            }
            return users.get(0);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception ex) {
            throw new BusinessException(500, "用户查询失败: " + ex.getMessage());
        }
    }

    private User findUserById(Long userId) {
        String sql = "SELECT id, username, password, full_name, role, enabled FROM `user` WHERE id = ? LIMIT 1";
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, userId);
            if (rows.isEmpty()) {
                return null;
            }
            Map<String, Object> row = rows.get(0);
            Object enabledValue = row.get("enabled");
            boolean enabled = parseEnabled(enabledValue);
            return User.builder()
                    .id(Long.valueOf(String.valueOf(row.get("id"))))
                    .username(row.get("username") == null ? null : String.valueOf(row.get("username")))
                    .password(row.get("password") == null ? null : String.valueOf(row.get("password")))
                    .fullName(row.get("full_name") == null ? null : String.valueOf(row.get("full_name")))
                    .role(row.get("role") == null ? null : String.valueOf(row.get("role")))
                    .enabled(enabled)
                    .build();
        } catch (Exception ex) {
            throw new BusinessException(500, "用户查询失败: " + ex.getMessage());
        }
    }

    private boolean parseEnabled(Object enabledValue) {
        if (enabledValue == null) {
            return true;
        }
        if (enabledValue instanceof Boolean boolValue) {
            return boolValue;
        }
        if (enabledValue instanceof Number numberValue) {
            return numberValue.intValue() != 0;
        }
        if (enabledValue instanceof byte[] bytes && bytes.length > 0) {
            return bytes[0] != 0;
        }
        String text = String.valueOf(enabledValue).trim();
        if ("1".equals(text)) {
            return true;
        }
        if ("0".equals(text)) {
            return false;
        }
        return Boolean.parseBoolean(text);
    }
}
