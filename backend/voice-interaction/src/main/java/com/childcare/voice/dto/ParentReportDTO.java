package com.childcare.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 家长学习报告DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParentReportDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 孩子姓名
     */
    private String childName;
    
    /**
     * 孩子年级
     */
    private String childGrade;
    
    /**
     * 本周学习时长（小时）
     */
    private Double weeklyLearningTime;
    
    /**
     * 综合掌握度（百分比）
     */
    private Integer comprehensionRate;
    
    /**
     * 薄弱知识点
     */
    private List<String> weakPoints;
    
    /**
     * 高频提问
     */
    private List<String> topQuestions;
    
    /**
     * 情绪趋势描述
     */
    private String emotionTrend;
    
    /**
     * 改进建议
     */
    private List<String> suggestions;
}
