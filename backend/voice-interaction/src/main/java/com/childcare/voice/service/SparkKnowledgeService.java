package com.childcare.voice.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.childcare.voice.dto.SparkKnowledgeUploadResponseDTO;
import com.childcare.voice.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

@Service
public class SparkKnowledgeService {

    @Value("${xfyun.spark-knowledge.app-id}")
    private String appId;

    @Value("${xfyun.spark-knowledge.api-secret}")
    private String apiSecret;

    @Value("${xfyun.spark-knowledge.http-host:https://chatdoc.xfyun.cn}")
    private String httpHost;

    @Value("${xfyun.spark-knowledge.ws-host:wss://chatdoc.xfyun.cn}")
    private String wsHost;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    public SparkKnowledgeUploadResponseDTO uploadKnowledgeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }

        try {
            long timestamp = Instant.now().getEpochSecond();
            String signature = buildSparkSignature(timestamp);
            String boundary = "----CodexBoundary" + UUID.randomUUID().toString().replace("-", "");

            byte[] body = buildMultipartBody(boundary, file);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(httpHost + "/openapi/v1/file/upload"))
                    .header("appId", appId)
                    .header("timestamp", String.valueOf(timestamp))
                    .header("signature", signature)
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JSONObject json = JSON.parseObject(response.body());
            ensureSuccess(json, "上传文件失败");

            JSONObject data = json.getJSONObject("data");
            String fileId = data == null ? null : data.getString("fileId");
            if (fileId == null || fileId.isBlank()) {
                throw new BusinessException(500, "上传成功但未获取到文件ID");
            }

            String status = fetchFileStatus(fileId);
            SparkKnowledgeUploadResponseDTO dto = new SparkKnowledgeUploadResponseDTO();
            dto.setFileId(fileId);
            dto.setFileStatus(status);
            dto.setDescription(file.getOriginalFilename() + " 上传成功");
            return dto;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "调用星火知识库上传失败: " + e.getMessage());
        }
    }

    public String askKnowledge(String question, List<String> fileIds) {
        if (question == null || question.isBlank()) {
            throw new BusinessException(400, "提问内容不能为空");
        }
        List<String> safeFileIds = fileIds == null ? Collections.emptyList() : fileIds;

        long timestamp = Instant.now().getEpochSecond();
        String signature = buildSparkSignature(timestamp);
        String wsUrl = wsHost + "/openapi/chat?appId=" + urlEncode(appId)
                + "&timestamp=" + timestamp
                + "&signature=" + urlEncode(signature);

        CompletableFuture<String> answerFuture = new CompletableFuture<>();
        StringBuilder answerBuilder = new StringBuilder();
        StringBuilder frameBuilder = new StringBuilder();

        WebSocket.Listener listener = new WebSocket.Listener() {
            @Override
            public void onOpen(WebSocket webSocket) {
                JSONObject payload = new JSONObject();
                payload.put("fileIds", safeFileIds);

                JSONArray messages = new JSONArray();
                JSONObject message = new JSONObject();
                message.put("role", "user");
                message.put("content", question);
                messages.add(message);
                payload.put("messages", messages);

                webSocket.sendText(payload.toJSONString(), true);
                webSocket.request(1);
            }

            @Override
            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                frameBuilder.append(data);
                if (last) {
                    JSONObject json = JSON.parseObject(frameBuilder.toString());
                    frameBuilder.setLength(0);

                    Integer code = json.getInteger("code");
                    if (code != null && code != 0) {
                        String errorMessage = json.getString("message");
                        answerFuture.completeExceptionally(new BusinessException(500, "星火知识库问答失败: " + errorMessage));
                        webSocket.abort();
                        return CompletableFuture.completedFuture(null);
                    }

                    String content = json.getString("content");
                    if (content != null && !content.isBlank()) {
                        answerBuilder.append(content);
                    }

                    Integer status = json.getInteger("status");
                    if (status != null && status == 2) {
                        answerFuture.complete(answerBuilder.toString());
                        webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "done");
                    }
                }

                webSocket.request(1);
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public void onError(WebSocket webSocket, Throwable error) {
                if (!answerFuture.isDone()) {
                    answerFuture.completeExceptionally(error);
                }
            }
        };

        try {
            httpClient.newWebSocketBuilder()
                    .buildAsync(URI.create(wsUrl), listener)
                    .join();
            String answer = answerFuture.get(45, TimeUnit.SECONDS);
            if (answer == null || answer.isBlank()) {
                throw new BusinessException(500, "星火知识库未返回有效回答");
            }
            return answer;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "调用星火知识库问答失败: " + e.getMessage());
        }
    }

    private String fetchFileStatus(String fileId) throws IOException, InterruptedException {
        long timestamp = Instant.now().getEpochSecond();
        String signature = buildSparkSignature(timestamp);
        String form = "fileIds=" + URLEncoder.encode(fileId, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(httpHost + "/openapi/v1/file/status"))
                .header("appId", appId)
                .header("timestamp", String.valueOf(timestamp))
                .header("signature", signature)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        JSONObject json = JSON.parseObject(response.body());
        ensureSuccess(json, "查询文件状态失败");

        JSONObject data = json.getJSONObject("data");
        if (data == null) {
            return "UNKNOWN";
        }
        JSONArray files = data.getJSONArray("files");
        if (files == null || files.isEmpty()) {
            return "UNKNOWN";
        }
        JSONObject file = files.getJSONObject(0);
        String fileStatus = file.getString("fileStatus");
        return fileStatus == null ? "UNKNOWN" : fileStatus;
    }

    private byte[] buildMultipartBody(String boundary, MultipartFile file) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeFormField(output, boundary, "fileType", "wiki");
        writeFormField(output, boundary, "parseType", "AUTO");
        writeFileField(output, boundary, "file", file.getOriginalFilename(), file.getBytes());
        output.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return output.toByteArray();
    }

    private void writeFormField(ByteArrayOutputStream output, String boundary, String fieldName, String value) throws IOException {
        output.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        output.write(("Content-Disposition: form-data; name=\"" + fieldName + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        output.write((value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private void writeFileField(ByteArrayOutputStream output, String boundary, String fieldName, String fileName, byte[] fileContent) throws IOException {
        String safeFileName = (fileName == null || fileName.isBlank()) ? "knowledge-file" : fileName;
        output.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        output.write(("Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + safeFileName + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        output.write(("Content-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        output.write(fileContent);
        output.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private void ensureSuccess(JSONObject json, String defaultMessage) {
        Integer code = json == null ? null : json.getInteger("code");
        if (code == null || code != 0) {
            String message = json == null ? defaultMessage : json.getString("message");
            throw new BusinessException(500, message == null || message.isBlank() ? defaultMessage : message);
        }
    }

    private String buildSparkSignature(long timestamp) {
        String auth = md5Hex(appId + timestamp);
        return hmacSha1Base64(auth, apiSecret);
    }

    private String md5Hex(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException(500, "生成MD5签名失败: " + e.getMessage());
        }
    }

    private String hmacSha1Base64(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA1");
            mac.init(secretKeySpec);
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            throw new BusinessException(500, "生成HMAC签名失败: " + e.getMessage());
        }
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
