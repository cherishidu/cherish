package com.childcare.voice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 知识库实体类
 */
@Entity
@Table(name = "knowledge_base")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeBase implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 学科（例如：数学、语文、英语等）
     */
    @Column(name = "subject", nullable = false, length = 50)
    private String subject;

    /**
     * 年级（例如：一年级、二年级等）
     */
    @Column(name = "grade", nullable = false, length = 50)
    private String grade;

    /**
     * 章节
     */
    @Column(name = "chapter", nullable = false, length = 200)
    private String chapter;

    /**
     * 题目/问题
     */
    @Column(name = "question", columnDefinition = "TEXT", nullable = false)
    private String question;

    /**
     * 答案
     */
    @Column(name = "answer", columnDefinition = "TEXT", nullable = false)
    private String answer;

    /**
     * 步骤答案（详细过程）
     */
    @Column(name = "step_answer", columnDefinition = "TEXT")
    private String stepAnswer;

    /**
     * 标签（逗号分隔）
     */
    @Column(name = "tags", length = 500)
    private String tags;
}
