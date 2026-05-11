import request from '@/services/http'

export interface XfyunIatAuthData {
  websocketUrl: string
  appId: string
}

export const getXfyunIatAuthUrl = (): Promise<XfyunIatAuthData> => {
  return request.get('/speech/xfyun/iat-auth-url')
}

export interface EmotionPredictResult {
  label: string
  confidence: number
  savedPath: string
}

/*export const predictEmotionByAudio = (audio: Blob): Promise<EmotionPredictResult> => {
  const formData = new FormData()
  formData.append('audio', audio, 'test.wav')
  return request.post('/emotion/predict-audio', formData)
}*/

export const predictEmotionByAudio = (audio: Blob): Promise<EmotionPredictResult> => {
  const formData = new FormData()
  formData.append('audio', audio, 'test.wav')
  return request.post('/emotion/predict-audio', formData, {
    timeout: 30000,   // 增加到30秒，避免后端处理模型超时
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}