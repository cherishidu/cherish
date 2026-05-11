package com.childcare.voice.service;

import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * 语音情感识别服务
 * 用于训练和评估情感识别模型
 */
@Service
public class EmotionRecognitionService {
    
    private static final String PYTHON_SCRIPT = "emotion_model.py";
    private static final String METRICS_FILE = "metrics.json";
    private static final String PREDICT_SCRIPT = "predict_audio.py";
    
    /**
     * 训练情感识别模型
     * @return 包含模型路径和状态的结果
     */
    public Map<String, Object> trainModel() {
        Map<String, Object> result = new HashMap<>();
        try {
            // 获取Python脚本路径
            String scriptPath = getResourcePath(PYTHON_SCRIPT);
            
            if (!Files.exists(Paths.get(scriptPath))) {
                result.put("success", false);
                result.put("error", "Python脚本不存在: " + scriptPath);
                return result;
            }
            
            // 使用虚拟环境Python路径
            String pythonPath = resolveProjectPath(".venv", "Scripts", "python.exe").toString();
            
            // 执行Python脚本
            ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "\"" + pythonPath + "\"", scriptPath);
            pb.redirectErrorStream(true);
            
            Process process = pb.start();
            
            // 捕获输出
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
                System.out.println(line); // 打印到控制台
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                result.put("success", true);
                result.put("message", "模型训练成功");
                result.put("output", output.toString());
                result.put("metrics", loadMetrics());
            } else {
                result.put("success", false);
                result.put("error", "Python脚本执行失败，退出码: " + exitCode);
                result.put("output", output.toString());
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            e.printStackTrace();
        }
        return result;
    }
    
    /**
     * 加载已训练模型的指标
     * @return 包含性能指标的JSON对象
     */
    public Map<String, Object> loadMetrics() {
        Map<String, Object> result = new HashMap<>();
        try {
            String metricsPath = getResourcePath(METRICS_FILE);
            
            if (!Files.exists(Paths.get(metricsPath))) {
                result.put("exists", false);
                result.put("message", "指标文件不存在");
                return result;
            }
            
            String content = new String(Files.readAllBytes(Paths.get(metricsPath)));
            JSONObject jsonObject = new JSONObject(content);
            
            result.put("exists", true);
            result.put("accuracy", jsonObject.optDouble("accuracy"));
            result.put("precision", jsonObject.optDouble("precision"));
            result.put("recall", jsonObject.optDouble("recall"));
            result.put("f1_score", jsonObject.optDouble("f1_score"));
            result.put("classes", jsonObject.optJSONArray("classes"));
            result.put("confusion_matrix", jsonObject.optJSONArray("confusion_matrix"));
            result.put("classification_report", jsonObject.optJSONObject("classification_report"));
            
        } catch (Exception e) {
            result.put("exists", false);
            result.put("error", e.getMessage());
            e.printStackTrace();
        }
        return result;
    }
    
    /**
     * 获取资源文件的绝对路径
     */
    private String getResourcePath(String filename) {
        try {
            String classPath = EmotionRecognitionService.class
                .getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI()
                .getPath();
            
            // 获取项目根目录
            Path resourcePath = Paths.get(classPath).getParent().getParent().getParent()
                .resolve("resources")
                .resolve(filename);
            
            return resourcePath.toString();
        } catch (Exception e) {
            // 备选方案：使用相对路径
            return "src/main/resources/" + filename;
        }
    }
    
    /**
     * 获取模型保存目录路径
     */
    public String getModelSaveDir() {
        return getResourcePath("saved_models");
    }
    
    /**
     * 获取性能指标摘要
     */
    public String getMetricsSummary() {
        Map<String, Object> metrics = loadMetrics();
        
        if (!(boolean)metrics.getOrDefault("exists", false)) {
            return "未找到性能指标数据";
        }
        
        StringBuilder summary = new StringBuilder();
        summary.append("=== 情感识别模型性能指标 ===\n");
        summary.append(String.format("准确率 (Accuracy): %.4f\n", 
            metrics.getOrDefault("accuracy", 0.0)));
        summary.append(String.format("精确率 (Precision): %.4f\n", 
            metrics.getOrDefault("precision", 0.0)));
        summary.append(String.format("召回率 (Recall): %.4f\n", 
            metrics.getOrDefault("recall", 0.0)));
        summary.append(String.format("F1 值: %.4f\n", 
metrics.getOrDefault("f1_score", 0.0)));
        
        Object classes = metrics.get("classes");
        if (classes != null) {
            summary.append("识别类别: ").append(classes).append("\n");
        }
        
        return summary.toString();
    }

    /**
     * 保存上传音频为 testdata/test.wav 并调用模型做情绪预测
     */
    public Map<String, Object> predictEmotionFromAudio(org.springframework.web.multipart.MultipartFile audio) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (audio == null || audio.isEmpty()) {
                result.put("success", false);
                result.put("error", "音频文件为空");
                return result;
            }

            Path testDataDir = resolveProjectPath("backend", "voice-interaction", "testdata");
            Files.createDirectories(testDataDir);
            Path targetFile = testDataDir.resolve("test.wav");
            Files.copy(audio.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);

            String scriptPath = getResourcePath(PREDICT_SCRIPT);
            String modelDirPath = getResourcePath("saved_models");
            
            // 使用虚拟环境Python路径
            String pythonPath = resolveProjectPath(".venv", "Scripts", "python.exe").toString();
            
            System.out.println("Script path: " + scriptPath);
            System.out.println("Model dir path: " + modelDirPath);
            System.out.println("Python path: " + pythonPath);
            System.out.println("Audio path: " + targetFile.toString());

            // 如果脚本路径不存在（在JAR中），将其提取到临时文件
            Path tempScriptPath = null;
            Path tempModelDir = null;
            if (!Files.exists(Paths.get(scriptPath))) {
                tempScriptPath = extractScriptToTemp(PREDICT_SCRIPT);
                scriptPath = tempScriptPath.toString();
                System.out.println("Using temp script path: " + scriptPath);
                
                // 同样提取模型文件到临时目录
                tempModelDir = extractModelFilesToTemp();
                modelDirPath = tempModelDir.toString();
                System.out.println("Using temp model dir: " + modelDirPath);
            }

            ProcessBuilder pb = new ProcessBuilder(
                "cmd", "/c", "\"" + pythonPath + "\"",
                scriptPath,
                "--audio", targetFile.toString(),
                "--model-dir", modelDirPath,
                "--topk", "3",
                "--json"
            );
            pb.redirectErrorStream(true);
            pb.environment().put("PYTHONIOENCODING", "utf-8");
            pb.environment().put("PYTHONUTF8", "1");
            Process process = pb.start();

            String jsonLine = null;
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    System.out.println("Python output: " + line); // 添加调试输出
                    if (line.startsWith("JSON_RESULT:")) {
                        jsonLine = line.substring("JSON_RESULT:".length()).trim();
                    }
                }
            }

            int exitCode = process.waitFor();
            System.out.println("Python script exit code: " + exitCode); // 添加调试输出
            System.out.println("Python script output: " + output.toString()); // 添加调试输出
            if (exitCode != 0) {
                result.put("success", false);
                result.put("error", "预测脚本执行失败，退出码: " + exitCode);
                result.put("output", output.toString());
                return result;
            }

            if (jsonLine == null || jsonLine.isEmpty()) {
                result.put("success", false);
                result.put("error", "预测脚本未返回结构化结果");
                result.put("output", output.toString());
                return result;
            }

            JSONObject json = new JSONObject(jsonLine);
            result.put("success", true);
            result.put("label", json.optString("label", "unknown"));
            result.put("confidence", json.optDouble("confidence", 0.0));
            result.put("savedPath", targetFile.toString());
            result.put("raw", json.toMap());
            return result;
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            return result;
        }
    }

    private Path resolveProjectPath(String... parts) {
        // 从项目根目录开始解析路径
        // JAR 运行时 user.dir 是 target 目录，需要向上追溯找到项目根目录
        Path currentDir = Paths.get(System.getProperty("user.dir"));
        Path projectRoot = currentDir.getParent().getParent().getParent(); // target -> voice-interaction -> backend -> 毕设
        
        // 如果路径不存在，尝试其他可能的位置
        if (!Files.exists(projectRoot.resolve(".venv"))) {
            // 尝试向上查找包含 .venv 的目录
            Path searchDir = currentDir;
            for (int i = 0; i < 5; i++) {
                if (Files.exists(searchDir.resolve(".venv"))) {
                    projectRoot = searchDir;
                    break;
                }
                searchDir = searchDir.getParent();
                if (searchDir == null) break;
            }
        }
        
        System.out.println("Resolved project root: " + projectRoot);
        Path p = projectRoot;
        for (String part : parts) {
            p = p.resolve(part);
        }
        return p;
    }

    /**
     * 从JAR资源中提取脚本到临时文件
     */
    private Path extractScriptToTemp(String scriptName) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(scriptName)) {
            if (is == null) {
                throw new IOException("Script not found in resources: " + scriptName);
            }
            Path tempFile = Files.createTempFile("predict_script", ".py");
            Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
            tempFile.toFile().deleteOnExit(); // JVM退出时删除临时文件
            return tempFile;
        }
    }

    /**
     * 从JAR资源中提取模型文件到临时目录
     */
    private Path extractModelFilesToTemp() throws IOException {
        Path tempDir = Files.createTempDirectory("emotion_model");
        tempDir.toFile().deleteOnExit();
        
        // 需要提取的文件列表
        String[] modelFiles = {
            "saved_models/Emotion_Voice_Detection_Model.h5",
            "saved_models/label_encoder.npy"
        };
        
        for (String filePath : modelFiles) {
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(filePath)) {
                if (is == null) {
                    throw new IOException("Model file not found in resources: " + filePath);
                }
                Path targetFile = tempDir.resolve(Paths.get(filePath).getFileName());
                Files.copy(is, targetFile, StandardCopyOption.REPLACE_EXISTING);
                targetFile.toFile().deleteOnExit();
            }
        }
        
        return tempDir;
    }
}
