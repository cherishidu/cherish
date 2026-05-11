package com.childcare.voice.controller;

import com.childcare.voice.dto.*;
import com.childcare.voice.dao.IMaterialUploadRepository;
import com.childcare.voice.repository.IKnowledgeBaseRepository;
import com.childcare.voice.repository.IWrongQuestionRepository;
import com.childcare.voice.service.MaterialUploadService;
import com.childcare.voice.service.VoiceTextProcessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 学生端 API 接口
 */
@Tag(name = "学生功能", description = "学生端相关接口：语音交互、知识答疑、学习数据等")
@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentController {

    private final MaterialUploadService materialUploadService;
    private final IKnowledgeBaseRepository knowledgeBaseRepository;
    private final IMaterialUploadRepository materialUploadRepository;
    private final IWrongQuestionRepository wrongQuestionRepository;
    private final VoiceTextProcessService voiceTextProcessService;

    /**
     * 获取学生学习数据
     * 
     * @return 学生学习概览数据
     */
    @Operation(summary = "获取学生学习数据")
    @GetMapping("/learning-data")
    public ApiResponse<StudentDataDTO> getLearningData() {
        // TODO: 实现获取学生学习数据逻辑
        // 1. 从数据库查询学生的学习数据
        // 2. 计算综合掌握度、薄弱知识点等
        // 3. 返回学生数据DTO
        return ApiResponse.success("获取学生数据成功");
    }
    
    /**
     * 提交语音问题
     * 
     * @param audio 音频文件（WAV格式）
     * @return AI回答和相关建议
     */
    @Operation(summary = "提交语音问题")
    @PostMapping("/voice-question")
    public ApiResponse<AIResponseDTO> submitVoiceQuestion(
            @RequestParam MultipartFile audio,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String recognizedText
    ) {
        VoiceTextProcessService.ProcessResult result =
                voiceTextProcessService.processVoiceToTextAndSegments(audio, userId, "student", recognizedText);

        AIResponseDTO response = AIResponseDTO.builder()
                .message("语音已转文本并入库，已完成分段处理")
                .actions(new String[]{"保存文本文件", "TextRank关键词提取", "分段数据入库"})
                .relatedTopics(new String[]{
                        "text_file=" + result.textFilePath(),
                        "segments=" + result.segmentCount()
                })
                .recognizedText(result.recognizedText())
                .textFilePath(result.textFilePath())
                .segmentCount(result.segmentCount())
                .build();
        return ApiResponse.success("语音提问已处理", response);
    }

    @Operation(summary = "获取最近一次语音转写落盘与分段结果")
    @GetMapping("/voice-text/latest")
    public ApiResponse<Map<String, Object>> getLatestVoiceText(
            @RequestParam(required = false) Long userId
    ) {
        Map<String, Object> data = voiceTextProcessService.getLatestTextAndSegments("student", userId);
        return ApiResponse.success("获取语音文本成功", data);
    }

    @Operation(summary = "语音模块结束后提交文本分段入库")
    @PostMapping("/voice-text/segment")
    public ApiResponse<AIResponseDTO> segmentRecognizedText(
            @RequestParam String recognizedText,
            @RequestParam(required = false) Long userId
    ) {
        VoiceTextProcessService.ProcessResult result =
                voiceTextProcessService.processRecognizedTextOnly(recognizedText, userId, "student", "recognizer-text");
        AIResponseDTO response = AIResponseDTO.builder()
                .message("文本分割完成")
                .recognizedText(result.recognizedText())
                .textFilePath(result.textFilePath())
                .segmentCount(result.segmentCount())
                .build();
        return ApiResponse.success("文本分割成功", response);
    }
    
    /**
     * 提交文本问题
     * 
     * @param question 问题文本
     * @return AI回答和相关建议
     */
    @Operation(summary = "提交文本问题")
    @PostMapping("/text-question")
    public ApiResponse<AIResponseDTO> submitTextQuestion(@RequestBody String question) {
        // TODO: 实现文本问题答疑逻辑
        // 1. 接收问题文本
        // 2. 调用知识库检索和生成服务
        // 3. 生成AI回答
        // 4. return response
        return ApiResponse.success("文本提问已处理");
    }
    
    /**
     * 获取聊天对话记录
     * 
     * @return 聊天历史记录列表
     */
    @Operation(summary = "获取聊天记录")
    @GetMapping("/chat-history")
    public ApiResponse<?> getChatHistory() {
        // TODO: 实现获取聊天记录逻辑
        // 从数据库查询该学生的所有对话记录
        return ApiResponse.success("获取聊天记录成功");
    }
    
    /**
     * 获取错题本
     * 
     * @param userId 用户ID（可选，如果不提供则从当前认证用户获取）
     * @return 错题列表
     */
    @Operation(summary = "获取错题本")
    @GetMapping("/error-questions")
    public ApiResponse<List<WrongQuestionDTO>> getErrorQuestions(
            @RequestParam(required = false) Long userId
    ) {
        // 如果没有提供userId，这里实际应该从当前认证用户中获取
        // 这里先使用传入的userId作为演示
        if (userId == null) {
            return ApiResponse.success("获取错题本成功", new java.util.ArrayList<>());
        }
        
        List<WrongQuestionDTO> result = wrongQuestionRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(wq -> WrongQuestionDTO.builder()
                        .id(wq.getId())
                        .question(wq.getQuestion())
                        .wrongAnswer(wq.getWrongAnswer())
                        .correctAnswer(wq.getCorrectAnswer())
                        .errorType(wq.getErrorType())
                        .subject(wq.getSubject())
                        .chapter(wq.getChapter())
                        .createdAt(wq.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        
        return ApiResponse.success("获取错题本成功", result);
    }
    
    /**
     * 获取情感分析结果
     * 
     * @return 情感分析数据
     */
    @Operation(summary = "获取情感分析")
    @GetMapping("/emotion-analysis")
    public ApiResponse<?> getEmotionAnalysis() {
        // TODO: 实现获取情感分析逻辑
        // 基于学生的语音、文字等数据进行情感识别
        return ApiResponse.success("获取情感分析成功");
    }

    /**
     * 学生上传学习资料
     */
    @Operation(summary = "学生上传学习资料")
    @PostMapping("/upload-material")
    public ApiResponse<MaterialUploadResponseDTO> uploadMaterial(
            @RequestParam Long userId,
            @RequestParam MultipartFile file,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description
    ) {
        MaterialUploadResponseDTO response = materialUploadService.uploadMaterial(
                file,
                userId,
                "student",
                null,
                title,
                description
        );
        return ApiResponse.success("文件上传成功", response);
    }

    /**
     * 获取知识库内容（多学科知识速览）
     * 
     * @return 知识库内容列表
     */
    @Operation(summary = "获取知识库内容")
    @GetMapping("/knowledge-base")
    public ApiResponse<List<KnowledgeBaseDTO>> getKnowledgeBase() {
        List<KnowledgeBaseDTO> result = knowledgeBaseRepository.findAll()
                .stream()
                .map(kb -> KnowledgeBaseDTO.builder()
                        .id(kb.getId())
                        .subject(kb.getSubject())
                        .grade(kb.getGrade())
                        .chapter(kb.getChapter())
                        .question(kb.getQuestion())
                        .answer(kb.getAnswer())
                        .stepAnswer(kb.getStepAnswer())
                        .tags(kb.getTags())
                        .build())
                .collect(Collectors.toList());
        return ApiResponse.success("获取知识库内容成功", result);
    }

    /**
     * 获取最新上传的学习材料
     * 
     * @param userId 用户ID
     * @return 最新上传的学习材料
     */
    @Operation(summary = "获取最新上传的学习材料")
    @GetMapping("/latest-material")
    public ApiResponse<MaterialUploadResponseDTO> getLatestMaterial(
            @RequestParam(required = false) Long userId
    ) {
        // 如果没有提供userId，可以从当前认证用户中获取
        // 这里先使用传入的userId，实际可能需要从Session或JWT token中获取
        if (userId != null) {
            List<MaterialUploadResponseDTO> materials = materialUploadRepository
                    .findByUploaderIdOrderByUploadTimeDesc(userId)
                    .stream()
                    .limit(1)
                    .map(m -> MaterialUploadResponseDTO.builder()
                            .id(m.getId())
                            .materialNo(m.getMaterialNo())
                            .uploaderId(m.getUploaderId())
                            .uploaderRole(m.getUploaderRole())
                            .targetChildId(m.getTargetChildId())
                            .title(m.getTitle())
                            .fileUrl(m.getFileUrl())
                            .parsedText(m.getParsedText())
                            .uploadTime(m.getUploadTime())
                            .build())
                    .collect(Collectors.toList());
            
            if (!materials.isEmpty()) {
                return ApiResponse.success("获取最新学习材料成功", materials.get(0));
            }
        }
        
        return ApiResponse.success("暂无学习材料", new MaterialUploadResponseDTO());
    }
}
