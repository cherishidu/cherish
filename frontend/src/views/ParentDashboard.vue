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
      <Card title="📊 学习概览 & 协同报告">
        <div class="grid-2col">
          <div>
            <p><strong>👧 孩子：</strong> 杨小乐 (三年级)</p>
            <p><strong>⏱️ 本周学习时长：</strong> 2.8小时 ↑12%</p>
            <p><strong>📉 薄弱知识点：</strong> 小数除法、比喻句识别</p>
            <ProgressBar :percentage="67" />
            <span>综合掌握度 67% → 较上周提升5%</span>
          </div>
          <div>
            <p><strong>📋 高频提问TOP3：</strong></p>
            <ul>
              <li>鸡兔同笼解法 (追问4次)</li>
              <li>单位换算口诀</li>
              <li>be动词用法</li>
            </ul>
            <p><strong>📌 建议干预节点：</strong> 周末练习小数除法，系统已推送动画微课。</p>
          </div>
        </div>
      </Card>
      
      <div class="grid-2col">
        <!-- 错题追踪 & 情绪报告 -->
        <Card title="🧾 错题追踪 & 情绪报告">
          <p>最近错题：3.6÷0.4，的地得混淆，英语第三人称单数</p>
          <div class="emotion-tag">😊 情绪趋势: 积极85% 沮丧3%</div>
          <button class="small-outline" @click="viewErrorQuestions">📑 查看完整错题本</button>
          <button class="small-outline" @click="pushReviewPlan">📧 推送复习计划至孩子端</button>
        </Card>
        
        <!-- 上传学习资料 -->
        <Card title="📤 上传学习资料 (新增)">
          <div class="file-upload">
            <label for="fileInput" style="cursor: pointer;">📁 点击上传 练习题/试卷/课外拓展</label>
            <input 
              id="fileInput"
              type="file" 
              style="display: none;" 
              ref="fileInputRef"
              accept=".pdf,.jpg,.jpeg,.png,.doc,.docx,.txt,.md,.csv,.xls,.xlsx"
              @change="handleFileUpload"
            >
            <p style="font-size: 12px; margin-top: 6px;">支持 PDF/图片/文档/Excel/CSV，上传后自动入库并补全信息</p>
            <button class="small-outline" @click="triggerFileInput" style="margin-top: 8px;">✨ 选择文件</button>
            <p v-if="uploadMessage" :class="['upload-msg', uploadOk ? 'ok' : 'err']">{{ uploadMessage }}</p>
          </div>
        </Card>
      </div>
      
      <Card title="🎯 个性化推荐 & 家长指导">
        <span class="badge">🌟 推荐复习：小数点的移动游戏</span>
        <span class="badge">📖 亲子共读：数学绘本《除法王国》</span>
        <span class="badge">🗣️ 英语每日口语挑战</span>
        <p style="margin-top: 10px;">✅ 家长可远程设定每日学习目标，查看完整语音答疑记录。</p>
      </Card>
    </div>
    
    <Footer text="👪 家长端支持上传资料、查看学习报告与干预建议" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { uploadLearningMaterial } from '@/api/parent'
import MainHeader from '@/components/common/MainHeader.vue'
import Card from '@/components/common/Card.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
import Footer from '@/components/common/Footer.vue'

const router = useRouter()
const authStore = useAuthStore()

const currentRole = ref('parent')
const userInfo = ref(authStore.userInfo)
const fileInputRef = ref<HTMLInputElement | null>(null)
const uploadMessage = ref('')
const uploadOk = ref(false)

const handleLogout = async () => {
  await authStore.logout()
  router.push('/login')
}

const handleFileUpload = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  
  if (file) {
    try {
      const userId = Number(userInfo.value.id)
      if (!userId) {
        throw new Error('缺少用户ID，请先登录后重试')
      }

      const resp: any = await uploadLearningMaterial(file, userId, {
        title: file.name
      })
      const importedCount = resp?.importedCount ?? 1
      uploadOk.value = true
      uploadMessage.value = `上传成功：已导入 ${importedCount} 条记录`
    } catch (error: any) {
      console.error('上传失败:', error)
      uploadOk.value = false
      const reason = error?.response?.data?.message || error?.message || '未知错误，请重试'
      uploadMessage.value = `上传失败：${reason}`
    } finally {
      if (target) {
        target.value = ''
      }
    }
  }
}

const triggerFileInput = () => {
  fileInputRef.value?.click()
}

const viewErrorQuestions = () => {
  alert('📑 查看完整错题本 - 功能开发中')
}

const pushReviewPlan = () => {
  alert('📧 推送复习计划至孩子端 - 功能开发中')
}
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
  margin-bottom: 24px;
}

.emotion-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: #fff3e3;
  border-radius: 40px;
  padding: 5px 14px;
  margin: 8px 4px 8px 0;
}

.file-upload {
  background: #f1f5f9;
  border-radius: 28px;
  padding: 12px;
  text-align: center;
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

.small-outline {
  background: white;
  border: 1px solid #cbd5e1;
  padding: 8px 16px;
  border-radius: 40px;
  cursor: pointer;
  font-weight: 500;
  transition: 0.2s;
  margin-top: 8px;
  margin-right: 8px;
}

.small-outline:hover {
  background: #f1f5f9;
}

.upload-msg {
  margin-top: 10px;
  font-size: 13px;
  padding: 8px 10px;
  border-radius: 10px;
}

.upload-msg.ok {
  color: #166534;
  background: #dcfce7;
}

.upload-msg.err {
  color: #991b1b;
  background: #fee2e2;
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
