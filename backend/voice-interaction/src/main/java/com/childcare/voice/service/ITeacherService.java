package com.childcare.voice.service;

/**
 * 教师服务接口
 */
public interface ITeacherService {
    
    /**
     * 获取班级数据分析
     * 
     * @param teacherId 教师ID
     * @return 班级分析数据
     */
    Object getClassDataAnalysis(Long teacherId);
    
    /**
     * 获取常见错题统计
     * 
     * @param teacherId 教师ID
     * @return 错题统计
     */
    Object getCommonErrorStats(Long teacherId);
    
    /**
     * 导出练习清单
     * 
     * @param teacherId 教师ID
     * @return 文件数据
     */
    byte[] exportPracticeList(Long teacherId);
    
    /**
     * 发送教学建议给学生
     * 
     * @param studentId 学生ID
     * @param suggestion 建议内容
     */
    void sendTeachingSuggestion(Long studentId, String suggestion);
}
