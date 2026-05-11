<template>
  <div class="app-wrapper login-page">
    <div class="login-container">
      <div class="login-title">📖 小智伴 · 智能语音答疑系统</div>
      <p class="login-subtitle">小学教育 | 语音交互 | 情感陪伴 | 家校协同</p>
      
      <div class="role-buttons">
        <div class="role-card" :class="{ active: selectedRole === 'student' }" @click="selectedRole = 'student'">
          <div class="role-emoji">🧒</div>
          <div class="role-name">学生端</div>
          <p class="role-desc">语音答疑 · 知识库 · 陪伴助手</p>
        </div>
        
        <div class="role-card" :class="{ active: selectedRole === 'parent' }" @click="selectedRole = 'parent'">
          <div class="role-emoji">👨‍👩‍👧</div>
          <div class="role-name">家长端</div>
          <p class="role-desc">学习报告 · 上传资料 · 协同辅导</p>
        </div>
        
        <div class="role-card" :class="{ active: selectedRole === 'teacher' }" @click="selectedRole = 'teacher'">
          <div class="role-emoji">🍎</div>
          <div class="role-name">教师端</div>
          <p class="role-desc">功能同学生端 · 辅助教学</p>
        </div>
      </div>

      <form class="login-form" @submit.prevent="handleLogin">
        <input
          v-model.trim="username"
          class="login-input"
          type="text"
          placeholder="请输入姓名或用户名"
          autocomplete="username"
        />
        <input
          v-model="password"
          class="login-input"
          type="password"
          placeholder="请输入密码"
          autocomplete="current-password"
        />
        <button class="login-btn" :disabled="submitting" type="submit">
          {{ submitting ? '登录中...' : '登录' }}
        </button>
      </form>
      
      <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>
      <p class="login-footer">先选择角色卡片，再输入姓名和密码进入对应页面</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import type { RoleType } from '@/types'

const router = useRouter()
const authStore = useAuthStore()
const selectedRole = ref<RoleType>('student')
const username = ref('')
const password = ref('')
const submitting = ref(false)
const errorMessage = ref('')

const handleLogin = async () => {
  if (!username.value || !password.value) {
    errorMessage.value = '请输入姓名(或用户名)和密码'
    return
  }

  try {
    submitting.value = true
    errorMessage.value = ''
    await authStore.login(selectedRole.value, username.value, password.value)

    // 根据角色跳转到对应页面
    const routeMap: Record<RoleType, string> = {
      student: '/student',
      parent: '/parent',
      teacher: '/teacher'
    }
    
    router.push(routeMap[selectedRole.value])
  } catch (error: any) {
    console.error('登录失败:', error)
    errorMessage.value = error?.response?.data?.message || error?.message || '登录失败，请重试'
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px;
}

.login-container {
  background: white;
  padding: 48px 32px;
  text-align: center;
  border-radius: 48px;
  max-width: 900px;
  width: 100%;
  box-shadow: 0 20px 35px -12px rgba(0, 0, 0, 0.15);
}

.login-title {
  font-size: 2rem;
  font-weight: 700;
  color: #1e3a5f;
  margin-bottom: 8px;
}

.login-subtitle {
  color: #4b6b8f;
  margin-top: 8px;
}

.role-buttons {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 24px;
  margin: 40px 0 20px;
}

.role-card {
  background: #f8fafc;
  border-radius: 40px;
  padding: 28px 32px;
  width: 200px;
  cursor: pointer;
  transition: all 0.2s;
  border: 2px solid #e2edf7;
  text-align: center;
}

.role-card:hover {
  border-color: #3b82f6;
  background: #eff6ff;
  transform: translateY(-5px);
}

.role-card.active {
  border-color: #2563eb;
  background: #dbeafe;
  box-shadow: 0 8px 20px -12px rgba(37, 99, 235, 0.8);
}

.role-emoji {
  font-size: 56px;
  margin-bottom: 12px;
}

.role-name {
  font-size: 1.5rem;
  font-weight: 600;
  color: #1e293b;
}

.role-desc {
  font-size: 13px;
  margin-top: 8px;
  color: #64748b;
}

.login-footer {
  margin-top: 32px;
  font-size: 13px;
  color: #6c86a3;
}

.login-form {
  max-width: 420px;
  margin: 8px auto 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.login-input {
  width: 100%;
  border: 1px solid #cbd5e1;
  border-radius: 10px;
  padding: 12px 14px;
  font-size: 14px;
}

.login-input:focus {
  outline: none;
  border-color: #3b82f6;
}

.login-btn {
  border: none;
  border-radius: 10px;
  padding: 12px 14px;
  color: #fff;
  background: #2563eb;
  font-weight: 600;
  cursor: pointer;
}

.login-btn:disabled {
  background: #94a3b8;
  cursor: not-allowed;
}

.error-message {
  margin-top: 12px;
  color: #b91c1c;
  font-size: 13px;
}

@media (max-width: 780px) {
  .login-container {
    padding: 32px 20px;
  }
  
  .role-buttons {
    flex-direction: column;
    align-items: center;
  }
  
  .role-card {
    width: 100%;
    max-width: 200px;
  }
}
</style>
