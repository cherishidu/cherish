package com.childcare.voice.controller;

import com.childcare.voice.dto.ApiResponse;
import com.childcare.voice.dto.MaterialUploadResponseDTO;
import com.childcare.voice.dto.ParentReportDTO;
import com.childcare.voice.service.MaterialUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 家长端 API 接口
 */
@Tag(name = "家长功能", description = "家长端相关接口：学习报告、上传资料、协同辅导等")
@RestController
@RequestMapping("/api/parent")
@RequiredArgsConstructor
public class ParentController {

    private final MaterialUploadService materialUploadService;
    
    /**
     * 获取孩子学习报告
     * 
     * @return 学习报告数据
     */
    @Operation(summary = "获取学习报告")
    @GetMapping("/learning-report")
    public ApiResponse<ParentReportDTO> getLearningReport() {
        // TODO: 实现获取学习报告逻辑
        // 1. 根据当前家长账户获取关联的孩子信息
        // 2. 查询孩子的学习数据
        // 3. 生成学习报告
        return ApiResponse.success("获取学习报告成功");
    }
    
    /**
     * 上传学习资料
     * 
     * @param file 上传的文件（PDF、图片、文档等）
     * @param fileType 文件类型
     * @return 上传结果
     */
    @Operation(summary = "上传学习资料")
    @PostMapping("/upload-material")
    public ApiResponse<MaterialUploadResponseDTO> uploadLearningMaterial(
            @RequestParam Long userId,
            @RequestParam MultipartFile file,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Long targetChildId,
            @RequestParam(required = false) String description) {
        MaterialUploadResponseDTO response = materialUploadService.uploadMaterial(
                file,
                userId,
                "parent",
                targetChildId,
                title,
                description
        );
        return ApiResponse.success("文件上传成功", response);
    }
    
    /**
     * 获取孩子学习进度
     * 
     * @return 学习进度数据
     */
    @Operation(summary = "获取学习进度")
    @GetMapping("/child-progress")
    public ApiResponse<?> getChildLearningProgress() {
        // TODO: 实现获取学习进度逻辑
        // 查询孩子的周学习进度、掌握度增长等
        return ApiResponse.success("获取学习进度成功");
    }
    
    /**
     * 获取错题本列表
     * 
     * @return 错题列表
     */
    @Operation(summary = "获取错题本")
    @GetMapping("/error-questions")
    public ApiResponse<?> getErrorQuestionsList() {
        // TODO: 实现获取错题本逻辑
        // 查询孩子的错题记录
        return ApiResponse.success("获取错题本成功");
    }
    
    /**
     * 推送复习计划至孩子端
     * 
     * @param planData 复习计划数据
     * @return 推送结果
     */
    @Operation(summary = "推送复习计划")
    @PostMapping("/push-review-plan")
    public ApiResponse<?> pushReviewPlan(@RequestBody Object planData) {
        // TODO: 实现推送复习计划逻辑
        // 1. 家长设定复习计划
        // 2. 将计划推送给孩子端
        // 3. 记录推送记录
        return ApiResponse.success("复习计划已推送");
    }
    
    /**
     * 获取推荐资源
     * 
     * @return 推荐资源列表
     */
    @Operation(summary = "获取推荐资源")
    @GetMapping("/recommended-resources")
    public ApiResponse<?> getRecommendedResources() {
        // TODO: 实现获取推荐资源逻辑
        // 基于孩子的薄弱知识点推荐相关学习资源
        return ApiResponse.success("获取推荐资源成功");
    }
}
