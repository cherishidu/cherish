package com.childcare.voice.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.childcare.voice.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

@Slf4j
@Service
public class TextRankKeywordService {

    @Value("${app.textrank.enabled:true}")
    private boolean enabled;

    @Value("${app.textrank.python-path:}")
    private String pythonPath;

    @Value("${app.textrank.project-dir:TextRank4ZH-master}")
    private String textRankProjectDir;

    @Value("${app.textrank.script-path:backend/voice-interaction/src/main/resources/textrank_keywords.py}")
    private String scriptPath;

    @Value("${app.textrank.topk:8}")
    private int topK;

    public List<String> extractKeywords(String text) {
        JSONObject json = runTextRankScript(text, "keywords");
        if (json == null) {
            return Collections.emptyList();
        }
        JSONArray keywords = json.getJSONArray("keywords");
        if (keywords == null || keywords.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (int i = 0; i < keywords.size(); i++) {
            String keyword = keywords.getString(i);
            if (StringUtils.hasText(keyword)) {
                result.add(keyword.trim());
            }
        }
        return result;
    }

    public List<String> semanticSegment(String text) {
        if (!StringUtils.hasText(text)) {
            return Collections.emptyList();
        }
        JSONObject json = runTextRankScript(text, "segments");
        if (json == null) {
            return fallbackSplit(text);
        }
        JSONArray segments = json.getJSONArray("segments");
        if (segments == null || segments.isEmpty()) {
            return fallbackSplit(text);
        }
        List<String> result = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            JSONObject item = segments.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String segmentText = item.getString("text");
            if (StringUtils.hasText(segmentText)) {
                result.add(segmentText.trim());
            }
        }
        return result.isEmpty() ? fallbackSplit(text) : result;
    }

    public String enrichParsedTextWithKeywords(String parsedText) {
        if (!StringUtils.hasText(parsedText)) {
            return parsedText;
        }
        List<String> keywords = extractKeywords(parsedText);
        if (keywords.isEmpty()) {
            return parsedText;
        }
        return "[keywords] " + String.join(", ", keywords) + "\n" + parsedText;
    }

    private Path resolvePath(Path projectRoot, String configuredPath) {
        Path candidate = Paths.get(configuredPath);
        if (candidate.isAbsolute()) {
            return candidate.normalize();
        }
        return projectRoot.resolve(configuredPath).normalize();
    }

    private JSONObject runTextRankScript(String text, String mode) {
        if (!enabled || !StringUtils.hasText(text)) {
            return null;
        }
        try {
            Path projectRoot = resolveProjectRoot();
            Path finalScriptPath = resolvePath(projectRoot, scriptPath);
            Path finalTextRankDir = resolvePath(projectRoot, textRankProjectDir);
            String finalPythonPath = StringUtils.hasText(pythonPath) ? pythonPath : "python";

            if (!Files.exists(finalScriptPath)) {
                throw new BusinessException("TextRank脚本不存在: " + finalScriptPath);
            }
            if (!Files.exists(finalTextRankDir)) {
                throw new BusinessException("TextRank项目目录不存在: " + finalTextRankDir);
            }

            ProcessBuilder pb = new ProcessBuilder(
                    finalPythonPath,
                    finalScriptPath.toString(),
                    "--text", text,
                    "--topk", String.valueOf(topK),
                    "--textrank-dir", finalTextRankDir.toString(),
                    "--mode", mode
            );
            pb.redirectErrorStream(true);
            pb.environment().put("PYTHONIOENCODING", "utf-8");
            pb.environment().put("PYTHONUTF8", "1");

            Process process = pb.start();
            String jsonLine = null;
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    if (line.startsWith("JSON_RESULT:")) {
                        jsonLine = line.substring("JSON_RESULT:".length()).trim();
                    }
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.warn("TextRank执行失败，mode={}, exitCode={}, output={}", mode, exitCode, output);
                return null;
            }
            if (!StringUtils.hasText(jsonLine)) {
                log.warn("TextRank未返回结构化结果, mode={}, output={}", mode, output);
                return null;
            }
            return JSON.parseObject(jsonLine);
        } catch (Exception e) {
            log.warn("TextRank执行异常，mode={}, error={}", mode, e.getMessage());
            return null;
        }
    }

    private List<String> fallbackSplit(String text) {
        String[] parts = Pattern.compile("[。！？!?；;\\n\\r]+").split(text);
        List<String> segments = new ArrayList<>();
        for (String part : parts) {
            String clean = part == null ? "" : part.trim();
            if (!clean.isEmpty()) {
                segments.add(clean);
            }
        }
        if (segments.isEmpty() && StringUtils.hasText(text)) {
            segments.add(text.trim());
        }
        return segments;
    }

    private Path resolveProjectRoot() {
        Path current = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        Path cursor = current;
        for (int i = 0; i < 8 && cursor != null; i++) {
            if (Files.exists(cursor.resolve("backend").resolve("voice-interaction"))
                    && Files.exists(cursor.resolve("TextRank4ZH-master"))) {
                return cursor;
            }
            cursor = cursor.getParent();
        }
        return current;
    }
}
