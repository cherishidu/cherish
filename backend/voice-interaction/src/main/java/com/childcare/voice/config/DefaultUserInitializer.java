package com.childcare.voice.config;

import com.childcare.voice.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultUserInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Integer userCount = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM `user`", Integer.class);
            if (userCount == null || userCount == 0) {
                log.info("检测到用户表为空，初始化默认账号...");
                insertDefaultUser("student01", "student123", "学生用户", "student");
                insertDefaultUser("parent01", "parent123", "家长用户", "parent");
                insertDefaultUser("teacher01", "teacher123", "教师用户", "teacher");
                log.info("默认账号初始化完成：student01/student123、parent01/parent123、teacher01/teacher123");
            }
        } catch (Exception e) {
            log.warn("默认用户初始化失败，可能数据库尚未准备好或表结构不一致：{}", e.getMessage());
        }
    }

    private void insertDefaultUser(String username, String password, String fullName, String role) {
        jdbcTemplate.update(
                "INSERT INTO `user` (username, password, full_name, role, enabled, create_time, update_time) VALUES (?, ?, ?, ?, ?, NOW(), NOW())",
                username, password, fullName, role, true
        );
    }
}
