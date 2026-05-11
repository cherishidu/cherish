import request from '@/services/http'
import type { StudentData, AIResponseData, KnowledgeBase } from '@/types'

/**
 * 获取学生学习数据
 */
export const getStudentData = (): Promise<StudentData> => {
  return request.get('/student/learning-data')
}

/**
 * 提交语音问题
 * @param audioBlob 音频文件
 */
export const submitVoiceQuestion = (audioBlob: Blob, recognizedText?: string): Promise<AIResponseData> => {
  const formData = new FormData()
  formData.append('audio', audioBlob, 'voice.wav')
  if (recognizedText?.trim()) {
    formData.append('recognizedText', recognizedText.trim())
  }
  const userInfoRaw = localStorage.getItem('userInfo')
  if (userInfoRaw) {
    try {
      const userInfo = JSON.parse(userInfoRaw)
      if (userInfo?.id) {
        formData.append('userId', String(userInfo.id))
      }
    } catch (_) {}
  }
  
  return request.post('/student/voice-question', formData)
}

export const getLatestVoiceText = (userId?: number): Promise<any> => {
  const params = userId ? { userId } : {}
  return request.get('/student/voice-text/latest', { params })
}

export const segmentVoiceText = (recognizedText: string, userId?: number): Promise<AIResponseData> => {
  const formData = new FormData()
  formData.append('recognizedText', recognizedText)
  if (userId) {
    formData.append('userId', String(userId))
  }
  return request.post('/student/voice-text/segment', formData)
}

/**
 * 获取聊天对话记录
 */
export const getChatHistory = (): Promise<any[]> => {
  return request.get('/student/chat-history')
}

/**
 * 发送文本问题
 * @param question 问题内容
 */
export const submitTextQuestion = (question: string): Promise<AIResponseData> => {
  return request.post('/student/text-question', { question })
}

/**
 * 获取学生错题本
 * @param userId 用户ID
 */
export const getErrorQuestions = (userId?: number) => {
  const params = userId ? { userId } : {}
  return request.get('/student/error-questions', { params })
}

/**
 * 获取情感分析结果
 */
export const getEmotionAnalysis = () => {
  return request.get('/student/emotion-analysis')
}

/**
 * 获取知识库内容（多学科知识速览）
 */
export const getKnowledgeBase = (): Promise<KnowledgeBase[]> => {
  return request.get('/student/knowledge-base')
}


/**
 * 上传学习材料文件
 * @param file 文件
 * @param description 文件描述
 */
export const uploadMaterial = (file: File, userId: number, description?: string): Promise<any> => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('userId', String(userId))
  if (description) {
    formData.append('description', description)
  }
  
  return request.post('/student/upload-material', formData)
}

/**
 * 获取最新上传的学习材料
 */
export const getLatestMaterial = (): Promise<any> => {
  return request.get('/student/latest-material')
}
