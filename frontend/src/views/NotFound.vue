<template>
  <div class="not-found">
    <h1>404</h1>
    <p>页面未找到</p>
    <RouterLink to="/login">返回登录</RouterLink>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<style scoped>
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #eef5ff;
}

h1 {
  font-size: 72px;
  color: #3b82f6;
}

p {
  font-size: 18px;
  color: #64748b;
  margin: 16px 0;
}

a {
  background: #3b82f6;
  color: white;
  padding: 10px 24px;
  border-radius: 8px;
  text-decoration: none;
  transition: 0.2s;
}

a:hover {
  background: #2563eb;
}
</style>
