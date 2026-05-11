package com.childcare.voice.controller;

import com.childcare.voice.dto.AIResponseDTO;
import com.childcare.voice.dto.ApiResponse;
import com.childcare.voice.dto.KnowledgeBaseDTO;
import com.childcare.voice.dto.MaterialUploadResponseDTO;
import com.childcare.voice.dto.WrongQuestionDTO;
import com.childcare.voice.entity.WrongQuestion;
import com.childcare.voice.repository.IKnowledgeBaseRepository;
import com.childcare.voice.repository.IWrongQuestionRepository;
import com.childcare.voice.service.MaterialUploadService;
import com.childcare.voice.service.VoiceTextProcessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 教师端 API 接口
 */
@Tag(name = "教师功能", description = "教师端相关接口：语音交互、班级数据分析、教学建议等")
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final MaterialUploadService materialUploadService;
    private final IKnowledgeBaseRepository knowledgeBaseRepository;
    private final IWrongQuestionRepository wrongQuestionRepository;
    private final VoiceTextProcessService voiceTextProcessService;

    /**
     * 提交教师语音问题
     * 
     * @param audio 音频文件
     * @return AI回答（带教学解析）
     */
    @Operation(summary = "提交教师语音问题")
    @PostMapping("/voice-question")
    public ApiResponse<AIResponseDTO> submitTeacherVoiceQuestion(
            @RequestParam MultipartFile audio,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String recognizedText
    ) {
        VoiceTextProcessService.ProcessResult result =
                voiceTextProcessService.processVoiceToTextAndSegments(audio, userId, "teacher", recognizedText);

        AIResponseDTO response = AIResponseDTO.builder()
                .message("教师语音已转文本并入库，已完成分段处理")
                .actions(new String[]{"保存文本文件", "TextRank关键词提取", "分段数据入库"})
                .relatedTopics(new String[]{
                        "text_file=" + result.textFilePath(),
                        "segments=" + result.segmentCount()
                })
                .recognizedText(result.recognizedText())
                .textFilePath(result.textFilePath())
                .segmentCount(result.segmentCount())
                .build();
        return ApiResponse.success("教师语音提问已处理", response);
    }

    @Operation(summary = "获取最近一次教师语音转写落盘与分段结果")
    @GetMapping("/voice-text/latest")
    public ApiResponse<Map<String, Object>> getLatestVoiceText(
            @RequestParam(required = false) Long userId
    ) {
        Map<String, Object> data = voiceTextProcessService.getLatestTextAndSegments("teacher", userId);
        return ApiResponse.success("获取教师语音文本成功", data);
    }

    @Operation(summary = "教师语音模块结束后提交文本分段入库")
    @PostMapping("/voice-text/segment")
    public ApiResponse<AIResponseDTO> segmentRecognizedText(
            @RequestParam String recognizedText,
            @RequestParam(required = false) Long userId
    ) {
        VoiceTextProcessService.ProcessResult result =
                voiceTextProcessService.processRecognizedTextOnly(recognizedText, userId, "teacher", "recognizer-text");
        AIResponseDTO response = AIResponseDTO.builder()
                .message("文本分割完成")
                .recognizedText(result.recognizedText())
                .textFilePath(result.textFilePath())
                .segmentCount(result.segmentCount())
                .build();
        return ApiResponse.success("教师文本分割成功", response);
    }
    
    /**
     * 获取班级数据分析
     * 
     * @return 班级数据分析结果
     */
    @Operation(summary = "获取班级数据分析")
    @GetMapping("/class-analysis")
    public ApiResponse<?> getClassDataAnalysis() {
        // TODO: 实现班级数据分析逻辑
        // 1. 查询该教师所教班级的各项数据
        // 2. 进行统计分析
        // 3. 返回分析结果
        return ApiResponse.success("班级数据分析成功");
    }
    
    /**
     * 获取常见错题统计
     * 
     * @return 常见错题统计
     */
    @Operation(summary = "获取常见错题统计")
    @GetMapping("/common-errors")
    public ApiResponse<?> getCommonErrorStats() {
        // TODO: 实现常见错题统计逻辑
        // 统计班级学生最常见的错题
        return ApiResponse.success("常见错题统计成功");
    }
    
    /**
     * 导出练习清单
     * 
     * @return 练习清单文件
     */
    @Operation(summary = "导出练习清单")
    @GetMapping("/export-practice-list")
    public ResponseEntity<byte[]> exportPracticeList() {
        List<WrongQuestion> records = wrongQuestionRepository.findAllByOrderByCreatedAtDesc();
        String csvContent = buildWrongQuestionsCsv(records);
        byte[] csvBytes = csvContent.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=wrong_question_export.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .contentLength(csvBytes.length)
                .body(csvBytes);
    }
    
    /**
     * 发送教学建议给学生
     * 
     * @param studentId 学生ID
     * @param suggestion 建议内容
     * @return 发送结果
     */
    @Operation(summary = "发送教学建议")
    @PostMapping("/send-suggestion")
    public ApiResponse<?> sendTeachingSuggestion(
            @RequestParam Long studentId,
            @RequestBody String suggestion) {
        // TODO: 实现发送教学建议逻辑
        // 1. 教师输入建议
        // 2. 发送给指定学生
        // 3. 记录发送记录
        return ApiResponse.success("教学建议已发送");
    }

    /**
     * 获取班级或特定学生的错题
     * 
     * @param userId 学生ID（可选，如果不提供则获取所有错题）
     * @return 错题列表
     */
    @Operation(summary = "获取班级或学生的错题")
    @GetMapping("/error-questions")
    public ApiResponse<List<WrongQuestionDTO>> getErrorQuestions(
            @RequestParam(required = false) Long userId
    ) {
        List<WrongQuestionDTO> result;
        
        if (userId != null) {
            // 获取特定学生的错题
            result = wrongQuestionRepository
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
        } else {
            // 获取所有错题（班级参考数据）
            result = wrongQuestionRepository
                    .findAllByOrderByCreatedAtDesc()
                    .stream()
                    .map(this::toWrongQuestionDTO)
                    .collect(Collectors.toList());
        }
        
        return ApiResponse.success("获取错题成功", result);
    }

    private WrongQuestionDTO toWrongQuestionDTO(WrongQuestion wq) {
        return WrongQuestionDTO.builder()
                .id(wq.getId())
                .question(wq.getQuestion())
                .wrongAnswer(wq.getWrongAnswer())
                .correctAnswer(wq.getCorrectAnswer())
                .errorType(wq.getErrorType())
                .subject(wq.getSubject())
                .chapter(wq.getChapter())
                .createdAt(wq.getCreatedAt())
                .build();
    }

    private String buildWrongQuestionsCsv(List<WrongQuestion> records) {
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("id,userId,question,wrongAnswer,correctAnswer,errorType,subject,chapter,createdAt,updatedAt\n");

        for (WrongQuestion record : records) {
            csv.append(csvEscape(record.getId())).append(',')
                    .append(csvEscape(record.getUserId())).append(',')
                    .append(csvEscape(record.getQuestion())).append(',')
                    .append(csvEscape(record.getWrongAnswer())).append(',')
                    .append(csvEscape(record.getCorrectAnswer())).append(',')
                    .append(csvEscape(record.getErrorType())).append(',')
                    .append(csvEscape(record.getSubject())).append(',')
                    .append(csvEscape(record.getChapter())).append(',')
                    .append(csvEscape(record.getCreatedAt())).append(',')
                    .append(csvEscape(record.getUpdatedAt()))
                    .append('\n');
        }
        return csv.toString();
    }

    private String csvEscape(Object value) {
        if (value == null) {
            return "\"\"";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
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
     * 教师上传学习资料
     */
    @Operation(summary = "教师上传学习资料")
    @PostMapping("/upload-material")
    public ApiResponse<MaterialUploadResponseDTO> uploadMaterial(
            @RequestParam Long userId,
            @RequestParam MultipartFile file,
            @RequestParam(required = false) Long targetChildId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description
    ) {
        MaterialUploadResponseDTO response = materialUploadService.uploadMaterial(
                file,
                userId,
                "teacher",
                targetChildId,
                title,
                description
        );
        return ApiResponse.success("文件上传成功", response);
    }
}
