// 用户角色类型
export type RoleType = 'student' | 'parent' | 'teacher'

// 聊天消息类型
export interface ChatMessage {
  id: string
  sender: 'user' | 'ai'
  role: RoleType
  content: string
  timestamp: Date
  audioUrl?: string
  actions?: string[]
}

// 学生数据
export interface StudentData {
  comprehensionRate: number
  weeklyLearningTime: number
  weakPoints: string[]
  topQuestions: string[]
  recentErrors: string[]
  emotionTrend: {
    positive: number
    sad: number
  }
}

// 家长报告
export interface ParentReport {
  childName: string
  childGrade: string
  weeklyLearningTime: number
  comprehensionRate: number
  weakPoints: string[]
  topQuestions: string[]
  emotionTrend: string
  suggestions: string[]
}

// 登录请求
export interface LoginRequest {
  role: RoleType
  username: string
  password: string
}

// 登录响应
export interface LoginResponse {
  token: string
  userId: number
  username: string
  role: RoleType
  fullName?: string
}

// 语音识别请求
export interface VoiceRecognitionRequest {
  audio: Blob
  role: RoleType
}

// 知识库条目
export interface KnowledgeItem {
  id: number
  subject: string
  grade: string
  chapter: string
  question: string
  answer: string
  stepAnswer?: string
  tags?: string
}

// 知识库（与KnowledgeItem相同结构）
export type KnowledgeBase = KnowledgeItem

// AI回答响应
export interface AIResponseData {
  message: string
  actions: string[]
  relatedTopics?: string[]
  audioUrl?: string
  recognizedText?: string
  textFilePath?: string
  segmentCount?: number
}
