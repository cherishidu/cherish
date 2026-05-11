package com.childcare.voice.service;

import com.childcare.voice.dao.IVoiceTextSegmentRepository;
import com.childcare.voice.entity.VoiceTextSegment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VoiceTextProcessService {

    private final TextRankKeywordService textRankKeywordService;
    private final IVoiceTextSegmentRepository voiceTextSegmentRepository;

    @Value("${app.voice-text.storage-dir:uploads/voice-text}")
    private String voiceTextStorageDir;
    @Value("${app.voice-text.snapshot-file:textrank_verify.txt}")
    private String snapshotFile;
    @Value("${app.voice-text.allow-placeholder:false}")
    private boolean allowPlaceholderText;

    public ProcessResult processVoiceToTextAndSegments(
            MultipartFile audio,
            Long userId,
            String userRole,
            String recognizedTextInput
    ) {
        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException("音频文件不能为空");
        }
        String role = StringUtils.hasText(userRole) ? userRole.trim().toLowerCase() : "unknown";
        try {
            Path saveDir = Paths.get(voiceTextStorageDir).toAbsolutePath().normalize();
            Files.createDirectories(saveDir);

            String baseName = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                    + "-" + UUID.randomUUID().toString().substring(0, 8);
            Path audioPath = saveDir.resolve(baseName + getAudioExtension(audio.getOriginalFilename()));
            Files.copy(audio.getInputStream(), audioPath);

            String recognizedText = normalizeRecognizedText(recognizedTextInput);
            if (!StringUtils.hasText(recognizedText)) {
                if (allowPlaceholderText) {
                    recognizedText = buildPlaceholderRecognizedText(audio, userRole);
                } else {
                    throw new IllegalArgumentException("未接收到语音转写文本，请完成转写后再提交");
                }
            }
            Path textPath = saveDir.resolve(baseName + ".txt");
            Files.writeString(textPath, recognizedText, StandardCharsets.UTF_8);
            writeSnapshot(recognizedText);

            List<String> segments = textRankKeywordService.semanticSegment(recognizedText);
            List<VoiceTextSegment> rows = new ArrayList<>();
            for (int i = 0; i < segments.size(); i++) {
                String segment = segments.get(i);
                List<String> keywords = textRankKeywordService.extractKeywords(segment);
                rows.add(VoiceTextSegment.builder()
                        .userId(userId)
                        .userRole(role)
                        .sourceFilename(audio.getOriginalFilename())
                        .textFilePath(textPath.toString())
                        .segmentIndex(i + 1)
                        .segmentText(segment)
                        .keywords(String.join(",", keywords))
                        .build());
            }
            voiceTextSegmentRepository.saveAll(rows);
            return new ProcessResult(recognizedText, textPath.toString(), rows.size());
        } catch (IOException e) {
            throw new RuntimeException("语音文本处理失败: " + e.getMessage(), e);
        }
    }

    private String buildPlaceholderRecognizedText(MultipartFile audio, String userRole) {
        return "【语音转写占位】角色:" + userRole + "，文件:" + audio.getOriginalFilename()
                + "。请在此处接入真实ASR文本后替换该内容。";
    }

    private String normalizeRecognizedText(String recognizedTextInput) {
        if (!StringUtils.hasText(recognizedTextInput)) {
            return "";
        }
        String normalized = recognizedTextInput.trim();
        if (normalized.startsWith("【语音转写占位】")) {
            return "";
        }
        return normalized;
    }

    private String getAudioExtension(String originalFileName) {
        if (!StringUtils.hasText(originalFileName) || !originalFileName.contains(".")) {
            return ".wav";
        }
        return originalFileName.substring(originalFileName.lastIndexOf("."));
    }

    public record ProcessResult(String recognizedText, String textFilePath, int segmentCount) {
    }

    public ProcessResult processRecognizedTextOnly(String recognizedTextInput, Long userId, String userRole, String sourceFilename) {
        String recognizedText = normalizeRecognizedText(recognizedTextInput);
        if (!StringUtils.hasText(recognizedText)) {
            throw new IllegalArgumentException("识别文本不能为空");
        }
        String role = StringUtils.hasText(userRole) ? userRole.trim().toLowerCase() : "unknown";
        try {
            Path saveDir = Paths.get(voiceTextStorageDir).toAbsolutePath().normalize();
            Files.createDirectories(saveDir);

            String baseName = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                    + "-" + UUID.randomUUID().toString().substring(0, 8);
            Path textPath = saveDir.resolve(baseName + ".txt");
            Files.writeString(textPath, recognizedText, StandardCharsets.UTF_8);
            writeSnapshot(recognizedText);

            List<String> segments = textRankKeywordService.semanticSegment(recognizedText);
            List<VoiceTextSegment> rows = new ArrayList<>();
            for (int i = 0; i < segments.size(); i++) {
                String segment = segments.get(i);
                List<String> keywords = textRankKeywordService.extractKeywords(segment);
                rows.add(VoiceTextSegment.builder()
                        .userId(userId)
                        .userRole(role)
                        .sourceFilename(sourceFilename)
                        .textFilePath(textPath.toString())
                        .segmentIndex(i + 1)
                        .segmentText(segment)
                        .keywords(String.join(",", keywords))
                        .build());
            }
            voiceTextSegmentRepository.saveAll(rows);
            return new ProcessResult(recognizedText, textPath.toString(), rows.size());
        } catch (IOException e) {
            throw new RuntimeException("文本分段入库失败: " + e.getMessage(), e);
        }
    }

    private void writeSnapshot(String recognizedText) {
        try {
            Path root = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
            Path snapshotPath = root.resolve(snapshotFile).normalize();
            Files.writeString(snapshotPath, recognizedText == null ? "" : recognizedText, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("写入 textrank_verify.txt 失败: {}", e.getMessage());
        }
    }

    public Map<String, Object> getLatestTextAndSegments(String userRole, Long userId) {
        String role = StringUtils.hasText(userRole) ? userRole.trim().toLowerCase() : "unknown";
        List<VoiceTextSegment> segments;
        if (userId != null) {
            segments = voiceTextSegmentRepository.findByUserRoleAndUserIdOrderByCreatedAtDescSegmentIndexAsc(role, userId);
        } else {
            segments = voiceTextSegmentRepository.findByUserRoleOrderByCreatedAtDescSegmentIndexAsc(role);
        }

        Map<String, Object> result = new HashMap<>();
        if (segments.isEmpty()) {
            result.put("exists", false);
            result.put("recognizedText", "");
            result.put("segmentCount", 0);
            result.put("segments", List.of());
            return result;
        }

        String filePath = segments.get(0).getTextFilePath();
        String textContent = "";
        try {
            textContent = Files.readString(Paths.get(filePath), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("读取落盘文本失败: {}", e.getMessage());
        }

        result.put("exists", true);
        result.put("textFilePath", filePath);
        result.put("recognizedText", textContent);
        result.put("segmentCount", segments.size());
        result.put("segments", segments);
        return result;
    }
}
