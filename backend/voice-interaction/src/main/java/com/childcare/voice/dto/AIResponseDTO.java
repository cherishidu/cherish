package com.childcare.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * AI回答响应DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AIResponseDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * AI回答内容
     */
    private String message;
    
    /**
     * 相关操作/建议
     */
    private String[] actions;
    
    /**
     * 相关知识点
     */
    private String[] relatedTopics;
    
    /**
     * 音频文件URL（可选）
     */
    private String audioUrl;

    /**
     * 语音识别文本
     */
    private String recognizedText;

    /**
     * 文本落盘路径
     */
    private String textFilePath;

    /**
     * 分段数量
     */
    private Integer segmentCount;
}
