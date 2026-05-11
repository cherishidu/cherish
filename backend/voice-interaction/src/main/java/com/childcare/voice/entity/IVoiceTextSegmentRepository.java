package com.childcare.voice.dao;

import com.childcare.voice.entity.VoiceTextSegment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IVoiceTextSegmentRepository extends JpaRepository<VoiceTextSegment, Long> {
    List<VoiceTextSegment> findByUserRoleAndUserIdOrderByCreatedAtDescSegmentIndexAsc(String userRole, Long userId);
    List<VoiceTextSegment> findByUserRoleOrderByCreatedAtDescSegmentIndexAsc(String userRole);
    Optional<VoiceTextSegment> findTopByUserRoleAndUserIdOrderByCreatedAtDesc(String userRole, Long userId);
}
