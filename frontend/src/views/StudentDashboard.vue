<template>
  <div class="app-wrapper">
    <!-- 顶部导航 -->
    <MainHeader 
      :role="currentRole"
      :user-name="userInfo.name"
      @logout="handleLogout"
    />
    
    <!-- 主内容区 -->
    <div class="dashboard">
      <div class="grid-2col">
        <!-- 左：语音交互 + 知识答疑核心区 -->
        <div>
          <Card title="🎤 语音交互 · 智能答疑">
            <div class="voice-section">
              <button class="voice-btn" @click="toggleVoiceRecognition">
                <span style="font-size: 32px;">🎙️</span>
                <span style="font-size: 14px;">{{ isRecognizing ? '点击 结束' : '点击 说话' }}</span>
              </button>
              <p class="voice-hint">"鸡兔同笼怎么列式？" "圆的周长公式"</p>
              <p class="voice-status">{{ recognitionStatusText }}</p>
              <div class="mic-level-panel">
                <div class="mic-level-track">
                  <div
                    class="mic-level-fill"
                    :class="{ active: isRecognizing }"
                    :style="{ width: `${micLevelPercent}%` }"
                  />
                </div>
                <p class="mic-level-text">{{ micLevelText }}</p>
              </div>
              <p v-if="latestVoiceText?.textFilePath" class="small-text">
                文本落盘：{{ latestVoiceText.textFilePath }}
              </p>
            </div>
            
            <!-- 聊天对话 -->
            <div class="chat-container">
              <ChatBubble 
                v-for="(msg, index) in chatMessages"
                :key="index"
                :message="msg"
              />
              <!-- 输入框 -->
              <div class="input-container">
                <input type="text" v-model="userInput" placeholder="请输入你的问题..." class="question-input" @keyup.enter="sendMessage" />
                <input
                  ref="qaFileInput"
                  type="file"
                  class="file-input"
                  accept=".pdf,.doc,.docx,.txt,.md,.xlsx,.xls,.ppt,.pptx,.jpg,.jpeg,.png"
                  @change="handleSparkKnowledgeFileSelect"
                />
                <button @click="triggerSparkFileInput" class="upload-chat-btn" :disabled="isSparkUploading">
                  {{ isSparkUploading ? '上传中...' : '上传文件' }}
                </button>
                <button @click="sendMessage" class="send-btn" :disabled="isAsking">
                  {{ isAsking ? '思考中...' : '发送' }}
                </button>
              </div>
            </div>
          </Card>
        </div>
        
        <!-- 右：情感陪伴 + 知识库速览 -->
        <div>
          <!-- 情感陪伴助手 -->
          <Card title="❤️ 情感陪伴小助手">
            <div class="emotion-section">
              <div class="emotion-tag">
                🎯 本次音频预测情绪:
                <strong>{{ latestPredictedEmotion }}</strong>
                <span v-if="latestPredictedConfidence !== null">（{{ (latestPredictedConfidence * 100).toFixed(1) }}%）</span>
                <span v-if="isPredictingEmotion">（识别中...）</span>
              </div>
              <p>✨ 小智伴：\"{{ emotionTipText }}\"</p>
              <ProgressBar :percentage="emotionConfidencePercent" />
              <p class="small-text" v-if="lastEmotionResult">📊 准确率: {{ emotionConfidencePercent }}% | 上次: {{ lastEmotionResult.emotion }}</p>
              <p class="small-text" v-else>🎯 情绪感知: 近三次提问语气平稳 → 已推送温和分步引导</p>
            </div>
          </Card>
          
          <!-- 多学科知识库 -->
          <Card title="📚 多学科知识库速览">
            <div class="knowledge-tags">
              <span class="badge">🐥 数学·三年级</span>
              <span class="badge">📖 语文·古诗词赏析</span>
              <span class="badge">🔤 英语·自然拼读</span>
              <span class="badge">🧪 科学·基础实验</span>
              <span class="badge">📐 几何图形入门</span>
            </div>
            <p v-if="latestMaterial && latestMaterial.parsedText" class="latest-material-preview">
              <strong>📌 最新更新：{{ latestMaterial.title }}</strong><br>
              {{ latestMaterial.parsedText.substring(0, 100) }}{{ latestMaterial.parsedText.length > 100 ? '...' : '' }}
            </p>
            <button @click="isKnowledgeModalOpen = true" class="knowledge-btn">
              🔍 浏览完整知识库
            </button>
          </Card>
          
          <!-- 学习足迹 -->
          <Card title="📒 我的学习足迹">
            <div>
              <p>📌 近期薄弱: {{ studentData.weakPoints.join('、') }}</p>
              <p>本周掌握度提升 +8%</p>
              <button class="small-outline" @click="viewErrorQuestions">📖 查看完整错题本</button>
            </div>
          </Card>
          
          <!-- 上传学习材料 -->
          <Card title="📤 上传学习材料">
            <div class="upload-section">
              <div class="file-input-wrapper">
                <input 
                  type="file" 
                  ref="fileInput"
                  @change="handleFileSelect"
                  class="file-input"
                  accept=".pdf,.doc,.docx,.jpg,.jpeg,.png,.txt"
                />
                <button class="upload-btn" @click="triggerFileInput">
                  <span style="font-size: 20px;">📎</span>
                  <span>选择文件</span>
                </button>
              </div>
              <input 
                v-if="selectedFile"
                type="text" 
                v-model="fileDescription" 
                placeholder="输入文件描述（可选）..." 
                class="description-input"
              />
              <div v-if="selectedFile" class="file-info">
                <p>📄 选中文件: {{ selectedFile.name }}</p>
                <p>📊 文件大小: {{ (selectedFile.size / 1024).toFixed(2) }} KB</p>
              </div>
              <button 
                v-if="selectedFile"
                @click="uploadFile"
                :disabled="isUploading"
                class="confirm-upload-btn"
              >
                {{ isUploading ? '上传中...' : '✓ 确认上传' }}
              </button>
              <div v-if="uploadMessage" :class="['upload-message', uploadMessageType]">
                {{ uploadMessage }}
              </div>
            </div>
          </Card>
        </div>
      </div>
    </div>
    
    
    <Footer text="🎓 小智伴 · 语音优先 | 情感反馈 | 个性化支持" />
    
    <!-- 知识库模态窗口 -->
    <KnowledgeModal 
      :isOpen="isKnowledgeModalOpen"
      @close="isKnowledgeModalOpen = false"
    />
    
    <!-- 错题本模态窗口 -->
    <ErrorQuestionsModal
      :isOpen="isErrorQuestionsModalOpen"
      :userId="Number(userInfo.id)"
      @close="isErrorQuestionsModalOpen = false"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useStudentStore } from '@/stores/student'
import { submitVoiceQuestion, uploadMaterial } from '@/api/student'
import { XfyunIatRecognizer } from '@/services/xfyunIat'
import { predictEmotionByAudio } from '@/api/speech'
import { askSparkKnowledge, uploadSparkKnowledgeFile } from '@/api/sparkKnowledge'
import MainHeader from '@/components/common/MainHeader.vue'
import Card from '@/components/common/Card.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
import ChatBubble from '@/components/common/ChatBubble.vue'
import Footer from '@/components/common/Footer.vue'
import KnowledgeModal from '@/components/common/KnowledgeModal.vue'
import ErrorQuestionsModal from '@/components/common/ErrorQuestionsModal.vue'
import type { ChatMessage } from '@/types'
import { getLatestMaterial } from '@/api/student'

const router = useRouter()
const authStore = useAuthStore()
const studentStore = useStudentStore()

const currentRole = ref('student')
const userInfo = ref(authStore.userInfo)
const studentData = ref(studentStore.studentData)
const chatMessages = ref<ChatMessage[]>([])
const userInput = ref('')
const qaFileInput = ref<HTMLInputElement>()
const fileInput = ref<HTMLInputElement>()
const selectedFile = ref<File | null>(null)
const fileDescription = ref('')
const isUploading = ref(false)
const uploadMessage = ref('')
const uploadMessageType = ref('success')
const isRecognizing = ref(false)
const recognitionStatusText = ref('点击麦克风后开始识别，文本会实时写入输入框')
const sparkFileIds = ref<string[]>([])
const isSparkUploading = ref(false)
const isAsking = ref(false)
const latestPredictedEmotion = ref('暂未识别')
const latestPredictedConfidence = ref<number | null>(null)
const isPredictingEmotion = ref(false)
const isKnowledgeModalOpen = ref(false)
const latestMaterial = ref<any>(null)
const latestVoiceText = ref<any>(null)
const isLoadingLatestMaterial = ref(false)
const lastEmotionResult = ref<{ emotion: string; confidence: number; timestamp: number } | null>(null)
const emotionTipText = ref('你提问的声音很清晰，保持专注，我们一起来解决难题！')
const emotionConfidencePercent = ref(70)
const isErrorQuestionsModalOpen = ref(false)
const isSegmentingText = ref(false)
const micLevelPercent = ref(0)
const micLevelText = ref('实时音量：待录音')

const rmsToPercent = (rms: number): number => {
  const clipped = Math.max(0, Math.min(1, rms))
  const boosted = Math.min(1, Math.sqrt(clipped) * 3.2)
  return Math.round(boosted * 100)
}

const recognizer = new XfyunIatRecognizer({
  onText: (text: string) => {
    userInput.value = text
  },
  onAudioReady: async (audio: Blob, recognizedText: string) => {
    if (!audio || audio.size === 0) return
    const finalRecognizedText = (recognizedText || userInput.value || '').trim()
    if (finalRecognizedText) {
      userInput.value = finalRecognizedText
    }
    isPredictingEmotion.value = true
    try {
      const result = await predictEmotionByAudio(audio)
      latestPredictedEmotion.value = result.label || 'unknown'
      latestPredictedConfidence.value = typeof result.confidence === 'number' ? result.confidence : null
      
      // 记录上次情绪识别结果
      lastEmotionResult.value = {
        emotion: latestPredictedEmotion.value,
        confidence: latestPredictedConfidence.value || 0,
        timestamp: Date.now()
      }
      
      // 根据情绪生成提示语句
      emotionConfidencePercent.value = Math.round((latestPredictedConfidence.value || 0) * 100)
      generateEmotionTip(latestPredictedEmotion.value)
    } catch (error) {
      latestPredictedEmotion.value = '识别失败'
      latestPredictedConfidence.value = null
      console.error('情绪识别失败:', error)
    } finally {
      isPredictingEmotion.value = false
    }

    if (!isSegmentingText.value) {
      isSegmentingText.value = true
      submitVoiceQuestion(audio, finalRecognizedText)
        .then((res) => {
          latestVoiceText.value = res
          if (res?.recognizedText) {
            userInput.value = res.recognizedText
          }
          recognitionStatusText.value = `情绪识别完成，文本已同步并分段 ${res?.segmentCount ?? 0} 条`
        })
        .catch((err) => {
          console.error('基于录音的文本处理失败:', err)
        })
        .finally(() => {
          isSegmentingText.value = false
        })
    }
  },
  onError: (message: string) => {
    recognitionStatusText.value = `识别失败：${message}`
  },
  onStatusChange: (recording: boolean) => {
    isRecognizing.value = recording
    recognitionStatusText.value = recording ? '正在识别中，请继续说话...' : '识别已结束，可点击发送提问'
    if (!recording) {
      micLevelPercent.value = 0
      micLevelText.value = '实时音量：待录音'
    }
  },
  onAudioLevel: (rms: number) => {
    const percent = rmsToPercent(rms)
    micLevelPercent.value = percent
    if (!isRecognizing.value) {
      micLevelText.value = '实时音量：待录音'
      return
    }
    micLevelText.value = percent <= 2
      ? '实时音量：0%（未检测到有效麦克风输入）'
      : `实时音量：${percent}%`
  }
}, {
  enableAudioCapture: true
})

const handleLogout = async () => {
  await authStore.logout()
  router.push('/login')
}

const toggleVoiceRecognition = async () => {
  if (isRecognizing.value) {
    recognizer.stop()
    return
  }

  try {
    await recognizer.start()
  } catch (error) {
    isRecognizing.value = false
    recognitionStatusText.value = `无法启动语音识别：${String(error)}`
  }
}

const sendMessage = async () => {
  if (!userInput.value.trim() || isAsking.value) {
    return
  }

  const question = userInput.value.trim()
  const newMessage: ChatMessage = {
    id: Date.now().toString(),
    sender: 'user',
    role: 'student',
    content: question,
    timestamp: new Date()
  }
  chatMessages.value.push(newMessage)
  userInput.value = ''
  isAsking.value = true

  try {
    const response = await askSparkKnowledge(question, sparkFileIds.value)
    chatMessages.value.push({
      id: `${Date.now()}-ai`,
      sender: 'ai',
      role: 'student',
      content: response.answer || '暂未获取到回答，请稍后重试。',
      timestamp: new Date()
    })
  } catch (error) {
    chatMessages.value.push({
      id: `${Date.now()}-ai-error`,
      sender: 'ai',
      role: 'student',
      content: `提问失败：${String(error)}`,
      timestamp: new Date()
    })
  } finally {
    isAsking.value = false
  }
}

const triggerSparkFileInput = () => {
  qaFileInput.value?.click()
}

const handleSparkKnowledgeFileSelect = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const files = target.files
  if (!files || files.length === 0 || isSparkUploading.value) {
    return
  }

  const file = files[0]
  isSparkUploading.value = true
  try {
    const response = await uploadSparkKnowledgeFile(file)
    if (!sparkFileIds.value.includes(response.fileId)) {
      sparkFileIds.value.push(response.fileId)
    }

    const statusText = response.fileStatus ? `（状态：${response.fileStatus}）` : ''
    chatMessages.value.push({
      id: `${Date.now()}-upload`,
      sender: 'ai',
      role: 'student',
      content: `知识库文件上传成功：${file.name}${statusText}`,
      timestamp: new Date()
    })
  } catch (error) {
    chatMessages.value.push({
      id: `${Date.now()}-upload-error`,
      sender: 'ai',
      role: 'student',
      content: `知识库文件上传失败：${String(error)}`,
      timestamp: new Date()
    })
  } finally {
    isSparkUploading.value = false
    target.value = ''
  }
}

const viewErrorQuestions = () => {
  isErrorQuestionsModalOpen.value = true
}

const triggerFileInput = () => {
  fileInput.value?.click()
}

const handleFileSelect = (event: Event) => {
  const target = event.target as HTMLInputElement
  const files = target.files
  if (files && files.length > 0) {
    selectedFile.value = files[0]
    // 检查文件大小 (限制10MB)
    if (selectedFile.value.size > 10 * 1024 * 1024) {
      uploadMessage.value = '❌ 文件过大，请选择小于10MB的文件'
      uploadMessageType.value = 'error'
      selectedFile.value = null
      return
    }
    uploadMessage.value = ''
  }
}

const uploadFile = async () => {
  if (!selectedFile.value) {
    uploadMessage.value = '❌ 请先选择文件'
    uploadMessageType.value = 'error'
    return
  }

  isUploading.value = true
  try {
    const userId = Number(userInfo.value.id)
    if (!userId) {
      throw new Error('缺少用户ID，请先登录后重试')
    }
    await uploadMaterial(selectedFile.value, userId, fileDescription.value)
    uploadMessage.value = '✓ 文件上传成功！'
    uploadMessageType.value = 'success'
    // 重置表单
    selectedFile.value = null
    fileDescription.value = ''
    if (fileInput.value) {
      fileInput.value.value = ''
    }
    // 3秒后清除消息
    setTimeout(() => {
      uploadMessage.value = ''
    }, 3000)
  } catch (error) {
    uploadMessage.value = '❌ 文件上传失败，请重试'
    uploadMessageType.value = 'error'
    console.error('上传文件失败:', error)
  } finally {
    isUploading.value = false
  }
}

// 根据情绪生成提示语句
const generateEmotionTip = (emotion: string) => {
  const emotionTips: Record<string, string> = {
    '高兴': '🎉 检测到你状态很好！保持这种积极心态，继续进步吧！',
    '开心': '😊 你现在情绪很放松，正是学习新知识的好时候！',
    '惊讶': '😲 有新发现？系统已为你准备了相关拓展内容！',
    '愤怒': '😤 检测到你可能遇到了难题，系统已为你准备了详细解析，慢慢来！',
    '着急': '⏰ 检测到你有点着急，深呼吸！系统已自动为你准备了线段图解法，试试看！',
    '厌烦': '😒 感觉有点烦？先休息一下，这道题换个角度思考会更清晰！',
    '难过': '😢 遇到困难了？没关系，让我们一起来解决这个难题！',
    '恐惧': '😨 感觉有点担心？这很正常，系统已为你准备了同类型题目的详细讲解！',
    '中性': '😐 你提问的声音很清晰，保持专注，我们一起来解决难题！',
    'unknown': '👂 正在识别你的状态，请稍等...'
  }
  emotionTipText.value = emotionTips[emotion] || emotionTips['中性']
}

onMounted(async () => {
  try {
    // 获取学生数据
    // const data = await getStudentData()
    // studentData.value = data
    
    // 获取最新上传的学习材料
    try {
      isLoadingLatestMaterial.value = true
      const response = await getLatestMaterial()
      if (response) {
        latestMaterial.value = response.data || response || {}
      }
    } catch (error) {
      console.error('获取最新材料失败:', error)
      latestMaterial.value = {}
    } finally {
      isLoadingLatestMaterial.value = false
    }
  } catch (error) {
    console.error('获取数据失败:', error)
  }
})

onBeforeUnmount(() => {
  recognizer.stop()
})
</script>

<style scoped>
.app-wrapper {
  min-height: 100vh;
  background: #eef5ff;
  display: flex;
  flex-direction: column;
}

.dashboard {
  flex: 1;
  padding: 28px 32px;
  max-width: 1300px;
  margin: 0 auto;
  width: 100%;
}

.grid-2col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
}

.voice-section {
  text-align: center;
  margin: 12px 0 20px;
}

.voice-btn {
  background: linear-gradient(145deg, #3b82f6, #2563eb);
  border: none;
  width: 90px;
  height: 90px;
  border-radius: 60px;
  box-shadow: 0 12px 20px -8px rgba(59, 130, 246, 0.4);
  cursor: pointer;
  transition: transform 0.1s;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: bold;
  margin: 0 auto;
}

.voice-btn:active {
  transform: scale(0.95);
}

.voice-hint {
  margin-top: 10px;
  color: #4b6b8f;
}

.voice-status {
  margin-top: 8px;
  color: #2563eb;
  font-size: 13px;
}

.mic-level-panel {
  margin: 8px auto 0;
  max-width: 320px;
}

.mic-level-track {
  width: 100%;
  height: 10px;
  background: #dbeafe;
  border-radius: 999px;
  overflow: hidden;
  border: 1px solid #bfdbfe;
}

.mic-level-fill {
  height: 100%;
  width: 0%;
  border-radius: 999px;
  background: linear-gradient(90deg, #60a5fa, #3b82f6);
  transition: width 80ms linear;
}

.mic-level-fill.active {
  background: linear-gradient(90deg, #22c55e, #3b82f6);
}

.mic-level-text {
  margin-top: 6px;
  font-size: 12px;
  color: #475569;
}

.chat-container {
  margin-top: 12px;
}

.input-container {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}

.question-input {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid #cbd5e1;
  border-radius: 20px;
  font-size: 14px;
  outline: none;
}

.question-input:focus {
  border-color: #3b82f6;
}

.send-btn {
  background: #3b82f6;
  color: white;
  border: none;
  padding: 10px 16px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
}

.send-btn:hover {
  background: #2563eb;
}

.send-btn:disabled {
  background: #93c5fd;
  cursor: not-allowed;
}

.upload-chat-btn {
  background: #f0f9ff;
  color: #1d4ed8;
  border: 1px dashed #3b82f6;
  padding: 10px 14px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
}

.upload-chat-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.emotion-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: #fff3e3;
  border-radius: 40px;
  padding: 5px 14px;
  margin: 4px;
}

.knowledge-tags {
  margin-bottom: 12px;
}

.small-text {
  font-size: 13px;
  margin-top: 8px;
  color: #4b6b8f;
}

.tip-box {
  background: #fef9e3;
  border-radius: 20px;
  padding: 10px;
  margin-top: 12px;
}

.badge {
  background: #eef2ff;
  color: #1e40af;
  padding: 6px 14px;
  border-radius: 40px;
  font-size: 0.8rem;
  font-weight: 500;
  display: inline-block;
  margin: 4px 4px 0 0;
}

.knowledge-btn {
  width: 100%;
  padding: 12px 16px;
  background: linear-gradient(145deg, #3b82f6, #2563eb);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  font-size: 16px;
  transition: all 0.2s;
  margin-top: 12px;
}

.knowledge-btn:hover {
  background: linear-gradient(145deg, #2563eb, #1d4ed8);
  box-shadow: 0 8px 16px rgba(59, 130, 246, 0.3);
  transform: translateY(-2px);
}

.knowledge-btn:active {
  transform: translateY(0);
}

.latest-material-preview {
  margin: 12px 0;
  padding: 10px 12px;
  background: #f0f9ff;
  border-left: 4px solid #3b82f6;
  border-radius: 4px;
  font-size: 13px;
  line-height: 1.5;
  color: #1e40af;
}

.small-outline {
  background: white;
  border: 1px solid #cbd5e1;
  padding: 8px 16px;
  border-radius: 40px;
  cursor: pointer;
  font-weight: 500;
  transition: 0.2s;
  margin-top: 8px;
}

.small-outline:hover {
  background: #f1f5f9;
}

.upload-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.file-input-wrapper {
  display: flex;
  gap: 8px;
}

.file-input {
  display: none;
}

.upload-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 16px;
  background: #f0f9ff;
  border: 2px dashed #3b82f6;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 500;
  color: #3b82f6;
  transition: all 0.2s;
}

.upload-btn:hover {
  background: #e0f2fe;
  border-color: #2563eb;
}

.description-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-size: 14px;
  outline: none;
}

.description-input:focus {
  border-color: #3b82f6;
}

.file-info {
  background: #f8fafc;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 13px;
  color: #475569;
}

.file-info p {
  margin: 4px 0;
}

.confirm-upload-btn {
  padding: 10px 16px;
  background: #3b82f6;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.2s;
}

.confirm-upload-btn:hover:not(:disabled) {
  background: #2563eb;
}

.confirm-upload-btn:disabled {
  background: #cbd5e1;
  cursor: not-allowed;
}

.upload-message {
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 14px;
  text-align: center;
}

.upload-message.success {
  background: #dcfce7;
  color: #166534;
}

.upload-message.error {
  background: #fee2e2;
  color: #991b1b;
}

@media (max-width: 780px) {
  .dashboard {
    padding: 20px;
  }
  
  .grid-2col {
    grid-template-columns: 1fr;
  }
}
</style>
