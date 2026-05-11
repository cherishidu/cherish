import request from '@/services/http'
import type { ParentReport } from '@/types'

/**
 * 获取家长学习报告
 */
export const getParentReport = (): Promise<ParentReport> => {
  return request.get('/parent/learning-report')
}

/**
 * 上传学习资料
 * @param file 文件
 * @param userId 上传用户ID
 * @param options 可选参数
 */
export const uploadLearningMaterial = (
  file: File,
  userId: number,
  options?: {
    title?: string
    targetChildId?: number
    description?: string
  }
) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('userId', String(userId))
  formData.append('fileType', getFileType(file.name))
  if (options?.title) {
    formData.append('title', options.title)
  }
  if (typeof options?.targetChildId === 'number') {
    formData.append('targetChildId', String(options.targetChildId))
  }
  if (options?.description) {
    formData.append('description', options.description)
  }
  
  return request.post('/parent/upload-material', formData)
}

/**
 * 获取孩子学习进度
 */
export const getChildLearningProgress = () => {
  return request.get('/parent/child-progress')
}

/**
 * 获取错题本
 */
export const getErrorQuestionsList = () => {
  return request.get('/parent/error-questions')
}

/**
 * 推送复习计划
 * @param planData 计划数据
 */
export const pushReviewPlan = (planData: any) => {
  return request.post('/parent/push-review-plan', planData)
}

/**
 * 获取班级推荐资源
 */
export const getRecommendedResources = () => {
  return request.get('/parent/recommended-resources')
}

const getFileType = (filename: string): string => {
  const ext = filename.split('.').pop()?.toLowerCase()
  if (ext === 'pdf') return 'pdf'
  if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp'].includes(ext || '')) return 'image'
  return 'document'
}
