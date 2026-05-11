package com.childcare.voice.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 错题记录表
 */
@Entity
@Table(name = "wrong_question")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WrongQuestion {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * 学生ID
     */
    @Column(name = "user_id")
    private Long userId;
    
    /**
     * 错题题目
     */
    @Column(name = "question", columnDefinition = "TEXT")
    private String question;
    
    /**
     * 错误答案
     */
    @Column(name = "wrong_answer", columnDefinition = "TEXT")
    private String wrongAnswer;
    
    /**
     * 正确答案
     */
    @Column(name = "correct_answer", columnDefinition = "TEXT")
    private String correctAnswer;
    
    /**
     * 错误类型
     */
    @Column(name = "error_type")
    private String errorType;
    
    /**
     * 所属科目
     */
    @Column(name = "subject")
    private String subject;
    
    /**
     * 所属章节
     */
    @Column(name = "chapter")
    private String chapter;
    
    /**
     * 创建时间
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
