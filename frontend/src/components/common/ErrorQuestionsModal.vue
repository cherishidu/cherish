<template>
  <div v-if="isOpen" class="modal-overlay" @click.self="closeModal">
    <div class="modal-container">
      <!-- 模态头部 -->
      <div class="modal-header">
        <h2>📖 我的错题本</h2>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      
      <!-- 模态内容 -->
      <div class="modal-content">
        <!-- 加载状态 -->
        <div v-if="isLoading" class="loading-state">
          <p>正在加载错题数据...</p>
        </div>
        
        <!-- 错误状态 -->
        <div v-else-if="errorMessage" class="error-state">
          <p>❌ {{ errorMessage }}</p>
          <button @click="loadErrorQuestions" class="retry-btn">重试</button>
        </div>
        
        <!-- 错题列表 -->
        <div v-else class="error-list">
          <!-- 统计信息 -->
          <div class="stats-section">
            <p>📊 总错题数: <strong>{{ errorQuestions.length }}</strong></p>
            <p v-if="errorTypeStats.length > 0">📈 错误类型分布:</p>
            <div class="type-stats">
              <span v-for="(stat, idx) in errorTypeStats" :key="idx" class="stat-badge">
                {{ stat.type }}: {{ stat.count }}
              </span>
            </div>
          </div>
          
          <!-- 搜索/过滤 -->
          <div class="filter-section">
            <input 
              v-model="searchQuery"
              type="text"
              placeholder="搜索题目或答案..."
              class="search-input"
            />
            <select v-model="selectedErrorType" class="filter-select">
              <option value="">所有错误类型</option>
              <option v-for="type in uniqueErrorTypes" :key="type" :value="type">
                {{ type }}
              </option>
            </select>
          </div>
          
          <!-- 错题项列表 -->
          <div v-if="filteredQuestions.length > 0" class="items-container">
            <div 
              v-for="(item, idx) in filteredQuestions" 
              :key="item.id"
              class="error-item"
            >
              <div class="item-header">
                <span class="index">{{ idx + 1 }}</span>
                <span class="error-badge" :class="getErrorTypeClass(item.errorType)">
                  {{ item.errorType || '其他' }}
                </span>
                <span v-if="item.subject" class="subject-tag">{{ item.subject }}</span>
                <span v-if="item.chapter" class="chapter-tag">{{ item.chapter }}</span>
              </div>
              
              <div class="item-content">
                <div class="question-section">
                  <label>📝 题目</label>
                  <p>{{ item.question }}</p>
                </div>
                
                <div class="answers-container">
                  <div class="answer-section wrong">
                    <label>❌ 你的答案</label>
                    <p>{{ item.wrongAnswer }}</p>
                  </div>
                  
                  <div class="answer-section correct">
                    <label>✅ 正确答案</label>
                    <p>{{ item.correctAnswer }}</p>
                  </div>
                </div>
                
                <div v-if="item.createdAt" class="time-section">
                  <small>🕐 {{ formatDate(item.createdAt) }}</small>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 空状态 -->
          <div v-else class="empty-state">
            <p>🎉 太棒了！目前还没有错题记录</p>
          </div>
          
          <!-- 分页信息 -->
          <div v-if="errorQuestions.length > 0" class="pagination-info">
            显示 {{ filteredQuestions.length }} / {{ errorQuestions.length }} 条错题
          </div>
        </div>
      </div>
      
      <!-- 模态底部 -->
      <div class="modal-footer">
        <button @click="closeModal" class="close-modal-btn">关闭</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { getErrorQuestions } from '@/api/student'

interface Props {
  isOpen: boolean
  userId?: number
}

interface Emits {
  (e: 'close'): void
}

interface WrongQuestion {
  id: number
  question: string
  wrongAnswer: string
  correctAnswer: string
  errorType: string
  subject?: string
  chapter?: string
  createdAt: string
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const errorQuestions = ref<WrongQuestion[]>([])
const isLoading = ref(false)
const errorMessage = ref('')
const searchQuery = ref('')
const selectedErrorType = ref('')

const filteredQuestions = computed(() => {
  return errorQuestions.value.filter(item => {
    const matchesSearch = !searchQuery.value || 
      item.question.includes(searchQuery.value) ||
      item.wrongAnswer.includes(searchQuery.value) ||
      item.correctAnswer.includes(searchQuery.value)
    
    const matchesType = !selectedErrorType.value || item.errorType === selectedErrorType.value
    
    return matchesSearch && matchesType
  })
})

const uniqueErrorTypes = computed(() => {
  return [...new Set(errorQuestions.value.map(q => q.errorType).filter(Boolean))]
})

const errorTypeStats = computed(() => {
  const stats: Record<string, number> = {}
  errorQuestions.value.forEach(q => {
    const type = q.errorType || '其他'
    stats[type] = (stats[type] || 0) + 1
  })
  return Object.entries(stats).map(([type, count]) => ({ type, count }))
})

const closeModal = () => {
  emit('close')
}

const formatDate = (dateStr: string) => {
  try {
    const date = new Date(dateStr)
    return date.toLocaleDateString('zh-CN') + ' ' + date.toLocaleTimeString('zh-CN')
  } catch {
    return dateStr
  }
}

const getErrorTypeClass = (errorType?: string) => {
  if (!errorType) return 'type-other'
  return `type-${errorType.toLowerCase()}`
}

const loadErrorQuestions = async () => {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const response = await getErrorQuestions(props.userId)
    if (!response) {
      errorQuestions.value = []
      return
    }
    errorQuestions.value = Array.isArray(response) ? response : (response.data || response || [])
    if (!Array.isArray(errorQuestions.value)) {
      errorQuestions.value = []
    }
  } catch (error) {
    errorMessage.value = `加载错题失败: ${error instanceof Error ? error.message : String(error)}`
    console.error('加载错题失败:', error)
  } finally {
    isLoading.value = false
  }
}

watch(() => props.isOpen, (newVal) => {
  if (newVal) {
    loadErrorQuestions()
  }
})

</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-container {
  background: white;
  border-radius: 12px;
  width: 90%;
  max-width: 900px;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}

.modal-header {
  padding: 20px 24px;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.modal-header h2 {
  margin: 0;
  font-size: 20px;
  color: #1e293b;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #64748b;
}

.close-btn:hover {
  color: #1e293b;
}

.modal-content {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

.loading-state,
.error-state,
.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: #64748b;
}

.error-state {
  background: #fef2f2;
  border-radius: 8px;
  border: 1px solid #fecaca;
}

.error-state p {
  margin: 0 0 16px 0;
  color: #991b1b;
}

.retry-btn {
  background: #ef4444;
  color: white;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 500;
}

.retry-btn:hover {
  background: #dc2626;
}

.empty-state {
  background: #f0fdf4;
  border-radius: 8px;
  border: 1px solid #bbf7d0;
  color: #15803d;
}

.stats-section {
  background: #eef5ff;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 20px;
}

.stats-section p {
  margin: 8px 0;
  color: #1e40af;
  font-weight: 500;
}

.type-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.stat-badge {
  background: #dbeafe;
  color: #1e40af;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.filter-section {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.search-input,
.filter-select {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 14px;
  outline: none;
}

.search-input:focus,
.filter-select:focus {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.items-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.error-item {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
  background: #f8fafc;
  transition: all 0.2s;
}

.error-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.item-header {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.index {
  background: #3b82f6;
  color: white;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  font-size: 12px;
}

.error-badge {
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
  color: white;
}

.error-badge.type-理解错误 {
  background: #f59e0b;
}

.error-badge.type-计算错误 {
  background: #ef4444;
}

.error-badge.type-粗心错误 {
  background: #f97316;
}

.error-badge.type-知识漏洞 {
  background: #6366f1;
}

.error-badge.type-other {
  background: #64748b;
}

.subject-tag,
.chapter-tag {
  background: #e0f2fe;
  color: #0369a1;
  padding: 2px 8px;
  border-radius: 3px;
  font-size: 12px;
  font-weight: 500;
}

.item-content {
  margin-top: 12px;
}

.question-section {
  margin-bottom: 12px;
}

.question-section label {
  display: block;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 4px;
  font-size: 14px;
}

.question-section p {
  margin: 0;
  padding: 8px 12px;
  background: white;
  border-radius: 4px;
  color: #475569;
  line-height: 1.5;
}

.answers-container {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin: 12px 0;
}

.answer-section {
  padding: 12px;
  border-radius: 4px;
}

.answer-section.wrong {
  background: #fee2e2;
  border-left: 3px solid #ef4444;
}

.answer-section.correct {
  background: #dcfce7;
  border-left: 3px solid #22c55e;
}

.answer-section label {
  display: block;
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 13px;
}

.answer-section p {
  margin: 0;
  color: #1e293b;
  font-size: 13px;
  line-height: 1.4;
}

.time-section {
  margin-top: 10px;
  text-align: right;
  color: #94a3b8;
}

.pagination-info {
  text-align: center;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #e2e8f0;
  color: #64748b;
  font-size: 14px;
}

.modal-footer {
  padding: 16px 24px;
  border-top: 1px solid #e2e8f0;
  display: flex;
  justify-content: flex-end;
}

.close-modal-btn {
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  padding: 10px 20px;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 500;
  transition: 0.2s;
}

.close-modal-btn:hover {
  background: #e2e8f0;
}

@media (max-width: 768px) {
  .modal-container {
    width: 95%;
    max-height: 90vh;
  }

  .answers-container {
    grid-template-columns: 1fr;
  }

  .filter-section {
    flex-direction: column;
  }

  .item-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
