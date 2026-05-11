package com.childcare.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 错题记录DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WrongQuestionDTO {
    
    private Long id;
    
    /**
     * 错题题目
     */
    private String question;
    
    /**
     * 错误答案
     */
    private String wrongAnswer;
    
    /**
     * 正确答案
     */
    private String correctAnswer;
    
    /**
     * 错误类型
     */
    private String errorType;
    
    /**
     * 所属科目
     */
    private String subject;
    
    /**
     * 所属章节
     */
    private String chapter;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
