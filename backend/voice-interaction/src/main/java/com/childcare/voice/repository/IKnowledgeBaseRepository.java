package com.childcare.voice.repository;

import com.childcare.voice.entity.KnowledgeBase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 知识库 Repository
 */
@Repository
public interface IKnowledgeBaseRepository extends JpaRepository<KnowledgeBase, Long> {
}
