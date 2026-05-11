package com.childcare.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 上传资料响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaterialUploadResponseDTO {
    private Long id;
    private String materialNo;
    private Long uploaderId;
    private String uploaderRole;
    private Long targetChildId;
    private String title;
    private String fileUrl;
    private String parsedText;
    private LocalDateTime uploadTime;
    private Integer importedCount;
}
