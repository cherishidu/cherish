import request from '@/services/http'

export interface SparkKnowledgeUploadResponse {
  fileId: string
  fileStatus: string
  description: string
}

export interface SparkKnowledgeAskResponse {
  answer: string
}

export const uploadSparkKnowledgeFile = (file: File): Promise<SparkKnowledgeUploadResponse> => {
  const formData = new FormData()
  formData.append('file', file)

  return request.post('/spark/knowledge/upload', formData)
}

export const askSparkKnowledge = (question: string, fileIds: string[]): Promise<SparkKnowledgeAskResponse> => {
  return request.post('/spark/knowledge/ask', {
    question,
    fileIds
  })
}
