package com.childcare.voice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 材料上传实体类
 */
@Entity
@Table(name = "material_upload")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaterialUpload implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 资料编号（业务编号）
     */
    @Column(name = "material_no", nullable = false, unique = true, length = 64)
    private String materialNo;

    /**
     * 上传用户ID
     */
    @Column(name = "uploader_id", nullable = false)
    private Long uploaderId;

    /**
     * 上传用户角色：student/parent/teacher
     */
    @Column(name = "uploader_role", nullable = false, length = 20)
    private String uploaderRole;

    /**
     * 目标学生ID（非必填）
     */
    @Column(name = "target_child_id")
    private Long targetChildId;

    /**
     * 资料标题
     */
    @Column(nullable = false, length = 200)
    private String title;

    /**
     * 文件路径
     */
    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;

    /**
     * 解析后的文本
     */
    @Column(name = "parsed_text", columnDefinition = "LONGTEXT")
    private String parsedText;

    /**
     * 上传时间
     */
    @Column(name = "upload_time", nullable = false, updatable = false)
    private LocalDateTime uploadTime;

    @PrePersist
    protected void onCreate() {
        if (uploadTime == null) {
            uploadTime = LocalDateTime.now();
        }
    }
}
