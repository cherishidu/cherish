package com.childcare.voice.controller;

import com.childcare.voice.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 语音服务相关接口（生成讯飞 WebSocket 鉴权地址）
 */
@RestController
@RequestMapping("/api/speech")
public class SpeechController {

    @Value("${xfyun.app-id}")
    private String appId;

    @Value("${xfyun.api-key}")
    private String apiKey;

    @Value("${xfyun.api-secret}")
    private String apiSecret;

    /**
     * 获取讯飞语音识别（IAT）WebSocket 鉴权 URL
     */
    @GetMapping("/xfyun/iat-auth-url")
    public ApiResponse<Map<String, String>> getIatAuthUrl() {
        String host = "iat-api.xfyun.cn";
        String path = "/v2/iat";
        String date = DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now(ZoneOffset.UTC));

        String signatureOrigin = "host: " + host + "\n" + "date: " + date + "\n" + "GET " + path + " HTTP/1.1";
        String signatureSha = hmacSha256Base64(apiSecret, signatureOrigin);
        String authorizationOrigin = "api_key=\"" + apiKey + "\", algorithm=\"hmac-sha256\", headers=\"host date request-line\", signature=\"" + signatureSha + "\"";
        String authorization = Base64.getEncoder().encodeToString(authorizationOrigin.getBytes(StandardCharsets.UTF_8));

        String websocketUrl = "wss://" + host + path
                + "?authorization=" + urlEncode(authorization)
                + "&date=" + urlEncode(date)
                + "&host=" + host;

        Map<String, String> data = new HashMap<>();
        data.put("websocketUrl", websocketUrl);
        data.put("appId", appId);
        return ApiResponse.success("获取讯飞语音识别鉴权地址成功", data);
    }

    private static String hmacSha256Base64(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("生成讯飞签名失败", e);
        }
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}
