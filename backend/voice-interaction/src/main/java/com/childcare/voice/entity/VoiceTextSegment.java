package com.childcare.voice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "voice_text_segment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoiceTextSegment implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_role", nullable = false, length = 20)
    private String userRole;

    @Column(name = "source_filename", length = 255)
    private String sourceFilename;

    @Column(name = "text_file_path", nullable = false, length = 500)
    private String textFilePath;

    @Column(name = "segment_index", nullable = false)
    private Integer segmentIndex;

    @Column(name = "segment_text", nullable = false, columnDefinition = "LONGTEXT")
    private String segmentText;

    @Column(name = "keywords", length = 1000)
    private String keywords;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
