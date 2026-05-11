package com.childcare.voice.service;

import com.childcare.voice.dto.ParentReportDTO;

/**
 * 家长服务接口
 */
public interface IParentService {
    
    /**
     * 获取孩子学习报告
     * 
     * @param parentId 家长ID
     * @return 学习报告
     */
    ParentReportDTO getLearningReport(Long parentId);
    
    /**
     * 上传学习资料
     * 
     * @param parentId 家长ID
     * @param filePath 文件路径
     * @param fileType 文件类型
     */
    void uploadLearningMaterial(Long parentId, String filePath, String fileType);
    
    /**
     * 获取孩子学习进度
     * 
     * @param parentId 家长ID
     * @return 学习进度数据
     */
    Object getChildLearningProgress(Long parentId);
    
    /**
     * 推送复习计划
     * 
     * @param parentId 家长ID
     * @param planData 计划内容
     */
    void pushReviewPlan(Long parentId, Object planData);
}
