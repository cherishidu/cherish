import request from '@/services/http'
import type { AIResponseData } from '@/types'

/**
 * 提交教师语音问题
 * @param audioBlob 音频文件
 */
export const submitTeacherVoiceQuestion = (audioBlob: Blob, recognizedText?: string): Promise<AIResponseData> => {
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
  
  return request.post('/teacher/voice-question', formData)
}

export const getLatestTeacherVoiceText = (userId?: number): Promise<any> => {
  const params = userId ? { userId } : {}
  return request.get('/teacher/voice-text/latest', { params })
}

export const segmentTeacherVoiceText = (recognizedText: string, userId?: number): Promise<AIResponseData> => {
  const formData = new FormData()
  formData.append('recognizedText', recognizedText)
  if (userId) {
    formData.append('userId', String(userId))
  }
  return request.post('/teacher/voice-text/segment', formData)
}

/**
 * 获取教师班级数据分析
 */
export const getClassDataAnalysis = () => {
  return request.get('/teacher/class-analysis')
}

/**
 * 获取常见错题统计
 */
export const getCommonErrorStats = () => {
  return request.get('/teacher/common-errors')
}

/**
 * 导出练习清单
 */
export const exportPracticeList = () => {
  return request.get('/teacher/export-practice-list', {
    responseType: 'blob'
  })
}

/**
 * 发送教学建议给学生
 * @param studentId 学生ID
 * @param suggestion 建议内容
 */
export const sendTeachingSuggestion = (studentId: string, suggestion: string) => {
  return request.post('/teacher/send-suggestion', {
    studentId,
    suggestion
  })
}

/**
 * 获取知识库内容（多学科知识速览）
 */
export const getKnowledgeBase = (): Promise<any> => {
  return request.get('/teacher/knowledge-base')
}

/**
 * 获取班级或学生的错题
 * @param userId 学生ID（可选）
 */
export const getErrorQuestions = (userId?: number) => {
  const params = userId ? { userId } : {}
  return request.get('/teacher/error-questions', { params })
}
