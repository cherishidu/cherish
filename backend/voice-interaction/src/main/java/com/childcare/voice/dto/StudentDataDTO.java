package com.childcare.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 学生学习数据DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentDataDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 综合掌握度（百分比）
     */
    private Integer comprehensionRate;
    
    /**
     * 本周学习时长（小时）
     */
    private Double weeklyLearningTime;
    
    /**
     * 薄弱知识点列表
     */
    private List<String> weakPoints;
    
    /**
     * 高频提问TOP3
     */
    private List<String> topQuestions;
    
    /**
     * 最近错题
     */
    private List<String> recentErrors;
    
    /**
     * 情绪趋势
     */
    private EmotionTrend emotionTrend;
    
    /**
     * 情绪趋势内部类
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmotionTrend {
        private Integer positive;
        private Integer sad;
    }
}
