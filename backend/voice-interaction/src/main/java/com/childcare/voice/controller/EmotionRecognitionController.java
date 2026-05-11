package com.childcare.voice.controller;

import com.childcare.voice.service.EmotionRecognitionService;
import com.childcare.voice.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

/**
 * 情感识别模型控制器
 * 提供模型训练和评估的REST接口
 */
@RestController
@RequestMapping("/api/emotion")
@CrossOrigin(origins = "*")
public class EmotionRecognitionController {
    
    @Autowired
    private EmotionRecognitionService emotionService;
    
    /**
     * 训练情感识别模型
     * POST /api/emotion/train
     */
    @PostMapping("/train")
    public ResponseEntity<Map<String, Object>> trainModel() {
        Map<String, Object> result = emotionService.trainModel();
        return ResponseEntity.ok(result);
    }
    
    /**
     * 获取模型性能指标
     * GET /api/emotion/metrics
     */
    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> getMetrics() {
        Map<String, Object> metrics = emotionService.loadMetrics();
        return ResponseEntity.ok(metrics);
    }
    
    /**
     * 获取模型指标摘要
     * GET /api/emotion/summary
     */
    @GetMapping("/summary")
    public ResponseEntity<String> getMetricsSummary() {
        String summary = emotionService.getMetricsSummary();
        return ResponseEntity.ok(summary);
    }
    
    /**
     * 获取模型保存目录
     * GET /api/emotion/model-dir
     */
    @GetMapping("/model-dir")
    public ResponseEntity<Map<String, String>> getModelDir() {
        Map<String, String> response = Map.of(
            "path", emotionService.getModelSaveDir()
        );
        return ResponseEntity.ok(response);
    }

    /**
     * 上传音频进行情绪预测
     * POST /api/emotion/predict-audio
     */
    @PostMapping("/predict-audio")
    public ApiResponse<Map<String, Object>> predictAudio(@RequestParam("audio") MultipartFile audio) {
        Map<String, Object> result = emotionService.predictEmotionFromAudio(audio);
        boolean success = Boolean.TRUE.equals(result.get("success"));
        if (!success) {
            return ApiResponse.error(String.valueOf(result.getOrDefault("error", "预测失败")));
        }
        return ApiResponse.success("情绪识别成功", result);
    }
}
