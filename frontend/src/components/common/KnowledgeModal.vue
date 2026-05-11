<template>
  <div v-if="isOpen" class="modal-overlay" @click.self="closeModal">
    <div class="modal-container">
      <!-- 模态头部 -->
      <div class="modal-header">
        <h2>📚 知识库浏览</h2>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      
      <!-- 模态内容 -->
      <div class="modal-content">
        <!-- 加载状态 -->
        <div v-if="isLoading" class="loading-state">
          <p>正在加载知识库数据...</p>
        </div>
        
        <!-- 错误状态 -->
        <div v-else-if="errorMessage" class="error-state">
          <p>❌ {{ errorMessage }}</p>
          <button @click="loadKnowledgeData" class="retry-btn">重试</button>
        </div>
        
        <!-- 知识列表 -->
        <div v-else class="knowledge-list">
          <!-- 搜索/过滤 -->
          <div class="filter-section">
            <input 
              v-model="searchQuery"
              type="text"
              placeholder="搜索知识点..."
              class="search-input"
            />
            <select v-model="selectedSubject" class="subject-select">
              <option value="">所有科目</option>
              <option value="数学">数学</option>
              <option value="语文">语文</option>
              <option value="英语">英语</option>
              <option value="科学">科学</option>
              <option value="社会">社会</option>
            </select>
          </div>
          
          <!-- 知识项列表 -->
          <div v-if="filteredKnowledge.length > 0" class="items-container">
            <div 
              v-for="item in filteredKnowledge" 
              :key="item.id"
              class="knowledge-item"
              @click="toggleExpandedItem(item.id)"
            >
              <!-- 折叠状态下的信息 -->
              <div class="item-header">
                <div class="item-title">
                  <span class="subject-tag">{{ item.subject }}</span>
                  <span class="grade-tag">{{ item.grade }}</span>
                  <h3>{{ item.question }}</h3>
                </div>
                <div class="toggle-icon" :class="{ expanded: expandedItemId === item.id }">
                  ⌄
                </div>
              </div>
              
              <!-- 展开状态下的详细信息 -->
              <div v-if="expandedItemId === item.id" class="item-content">
                <div class="content-section">
                  <label>📖 章节</label>
                  <p>{{ item.chapter }}</p>
                </div>
                <div class="content-section">
                  <label>❓ 题目</label>
                  <p>{{ item.question }}</p>
                </div>
                <div class="content-section">
                  <label>✅ 答案</label>
                  <p>{{ item.answer }}</p>
                </div>
                <div v-if="item.stepAnswer" class="content-section">
                  <label>📝 详细步骤</label>
                  <p>{{ item.stepAnswer }}</p>
                </div>
                <div v-if="item.tags" class="content-section">
                  <label>🏷️ 标签</label>
                  <div class="tags">
                    <span v-for="tag in item.tags.split(',').map(t => t.trim())" :key="tag" class="tag">
                      {{ tag }}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 空状态 -->
          <div v-else class="empty-state">
            <p>没有找到匹配的知识点</p>
          </div>
          
          <!-- 分页信息 -->
          <div v-if="filteredKnowledge.length > 0" class="pagination-info">
            显示 {{ filteredKnowledge.length }} / {{ knowledgeData.length }} 条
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
import { getKnowledgeBase } from '@/api/student'
import type { KnowledgeItem } from '@/types'

interface Props {
  isOpen: boolean
}

interface Emits {
  (e: 'close'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const knowledgeData = ref<KnowledgeItem[]>([])
const isLoading = ref(false)
const errorMessage = ref('')
const searchQuery = ref('')
const selectedSubject = ref('')
const expandedItemId = ref<number | null>(null)

const filteredKnowledge = computed(() => {
  return knowledgeData.value.filter(item => {
    const matchesSearch = !searchQuery.value || 
      item.question.includes(searchQuery.value) ||
      item.answer.includes(searchQuery.value) ||
      item.chapter.includes(searchQuery.value)
    
    const matchesSubject = !selectedSubject.value || item.subject === selectedSubject.value
    
    return matchesSearch && matchesSubject
  })
})

const closeModal = () => {
  emit('close')
}

const toggleExpandedItem = (id: number) => {
  expandedItemId.value = expandedItemId.value === id ? null : id
}

const loadKnowledgeData = async () => {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const response = await getKnowledgeBase()
    // HTTP拦截器已返回 data，且 getKnowledgeBase 类型为 KnowledgeItem[]
    knowledgeData.value = Array.isArray(response) ? response : []
  } catch (error) {
    errorMessage.value = `加载知识库失败: ${error instanceof Error ? error.message : String(error)}`
    console.error('加载知识库失败:', error)
  } finally {
    isLoading.value = false
  }
}

watch(() => props.isOpen, (newVal) => {
  if (newVal && knowledgeData.value.length === 0) {
    loadKnowledgeData()
  }
})

</script>

<style scoped>
/* 样式保持不变，此处省略以节省篇幅，实际开发中请完整保留 */
</style>
