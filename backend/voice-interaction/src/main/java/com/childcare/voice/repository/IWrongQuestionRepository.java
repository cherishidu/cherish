package com.childcare.voice.repository;

import com.childcare.voice.entity.WrongQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 错题记录Repository
 */
@Repository
public interface IWrongQuestionRepository extends JpaRepository<WrongQuestion, Long> {
    
    /**
     * 根据用户ID查询错题记录（按创建时间倒序）
     */
    List<WrongQuestion> findByUserIdOrderByCreatedAtDesc(Long userId);

    /**
     * 查询全部错题记录（按创建时间倒序）
     */
    List<WrongQuestion> findAllByOrderByCreatedAtDesc();
    
    /**
     * 根据用户ID查询错题数量
     */
    long countByUserId(Long userId);
}
