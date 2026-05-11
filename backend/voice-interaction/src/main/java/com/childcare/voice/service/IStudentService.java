package com.childcare.voice.service;

import com.childcare.voice.dto.StudentDataDTO;

/**
 * 学生服务接口
 */
public interface IStudentService {
    
    /**
     * 获取学生学习数据
     * 
     * @param studentId 学生ID
     * @return 学生学习数据
     */
    StudentDataDTO getLearningData(Long studentId);
    
    /**
     * 处理语音问题（ASR+答疑生成）
     * 
     * @param studentId 学生ID
     * @param audioPath 音频文件路径
     * @return AI回答
     */
    String processVoiceQuestion(Long studentId, String audioPath);
    
    /**
     * 保存聊天记录
     * 
     * @param studentId 学生ID
     * @param question 问题
     * @param answer 回答
     */
    void saveChatRecord(Long studentId, String question, String answer);
    
    /**
     * 记录错题
     * 
     * @param studentId 学生ID
     * @param questionId 题目ID
     */
    void recordErrorQuestion(Long studentId, Long questionId);
    
    /**
     * 分析学生情绪
     * 
     * @param studentId 学生ID
     * @return 情绪分析结果
     */
    Object analyzeEmotion(Long studentId);
}
