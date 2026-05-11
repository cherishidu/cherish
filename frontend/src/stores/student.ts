import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { ChatMessage, StudentData } from '@/types'

export const useStudentStore = defineStore('student', () => {
  // 状态
  const chatMessages = ref<ChatMessage[]>([])
  const studentData = ref<StudentData>({
    comprehensionRate: 67,
    weeklyLearningTime: 2.8,
    weakPoints: ['小数除法', '比喻句识别'],
    topQuestions: ['鸡兔同笼解法', '单位换算口诀', 'be动词用法'],
    recentErrors: ['3.6÷0.4', '的地得混淆', '英语第三人称单数'],
    emotionTrend: { positive: 85, sad: 3 }
  })

  // 添加聊天消息
  const addMessage = (message: ChatMessage) => {
    chatMessages.value.push(message)
  }

  // 获取学生数据
  const fetchStudentData = async () => {
    try {
      // const response = await studentApi.getStudentData()
      // studentData.value = response.data
    } catch (error) {
      console.error('获取学生数据失败:', error)
      throw error
    }
  }

  // 语音提问
  const submitVoiceQuestion = async (_audioBlob: Blob) => {
    try {
      // const response = await studentApi.submitVoiceQuestion(audioBlob)
      // return response.data
    } catch (error) {
      console.error('语音提问失败:', error)
      throw error
    }
  }

  return {
    chatMessages,
    studentData,
    addMessage,
    fetchStudentData,
    submitVoiceQuestion
  }
})
