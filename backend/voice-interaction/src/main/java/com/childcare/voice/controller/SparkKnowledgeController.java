package com.childcare.voice.controller;

import com.childcare.voice.dto.ApiResponse;
import com.childcare.voice.dto.SparkKnowledgeAskRequestDTO;
import com.childcare.voice.dto.SparkKnowledgeAskResponseDTO;
import com.childcare.voice.dto.SparkKnowledgeUploadResponseDTO;
import com.childcare.voice.service.SparkKnowledgeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "星火知识库", description = "星火知识库文件上传与文本问答")
@RestController
@RequestMapping("/api/spark/knowledge")
@RequiredArgsConstructor
public class SparkKnowledgeController {

    private final SparkKnowledgeService sparkKnowledgeService;

    @Operation(summary = "上传知识库文件")
    @PostMapping("/upload")
    public ApiResponse<SparkKnowledgeUploadResponseDTO> uploadKnowledgeFile(@RequestParam MultipartFile file) {
        SparkKnowledgeUploadResponseDTO response = sparkKnowledgeService.uploadKnowledgeFile(file);
        return ApiResponse.success("知识库文件上传成功", response);
    }

    @Operation(summary = "知识库文本问答")
    @PostMapping("/ask")
    public ApiResponse<SparkKnowledgeAskResponseDTO> askKnowledge(@RequestBody SparkKnowledgeAskRequestDTO request) {
        String answer = sparkKnowledgeService.askKnowledge(request.getQuestion(), request.getFileIds());
        return ApiResponse.success("问答成功", new SparkKnowledgeAskResponseDTO(answer));
    }
}
