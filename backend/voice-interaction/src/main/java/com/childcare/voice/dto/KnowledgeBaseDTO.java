package com.childcare.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识库数据传输对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeBaseDTO {
    
    /**
     * 知识库ID
     */
    private Long id;
    
    /**
     * 学科（例如：数学、语文、英语等）
     */
    private String subject;
    
    /**
     * 年级（例如：一年级、二年级等）
     */
    private String grade;
    
    /**
     * 章节
     */
    private String chapter;
    
    /**
     * 题目/问题
     */
    private String question;
    
    /**
     * 答案
     */
    private String answer;
    
    /**
     * 步骤答案（详细过程）
     */
    private String stepAnswer;
    
    /**
     * 标签（逗号分隔）
     */
    private String tags;
}
