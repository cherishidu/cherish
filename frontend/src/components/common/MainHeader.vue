<template>
  <div class="main-header">
    <div class="role-badge">
      <span v-if="role === 'student'">🧒 学生端</span>
      <span v-else-if="role === 'parent'">👪 家长端</span>
      <span v-else-if="role === 'teacher'">🍎 教师端</span>
      · {{ userName }}
    </div>
    <button class="logout-btn" @click="$emit('logout')">🚪 退出登录</button>
  </div>
</template>

<script setup lang="ts">
import type { RoleType } from '@/types'

defineProps<{
  role: RoleType | string
  userName: string
}>()

defineEmits<{
  logout: []
}>()
</script>

<style scoped>
.main-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #ffffff;
  padding: 16px 28px;
  border-bottom: 2px solid #eef2f8;
}

.role-badge {
  background: #eef2ff;
  padding: 8px 20px;
  border-radius: 40px;
  font-weight: 600;
  color: #2563eb;
}

.logout-btn {
  background: none;
  border: 1px solid #cbd5e1;
  padding: 6px 18px;
  border-radius: 40px;
  cursor: pointer;
  font-weight: 500;
  transition: 0.2s;
}

.logout-btn:hover {
  background: #f1f5f9;
}
</style>
