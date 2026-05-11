<template>
  <div :class="['chat-bubble', { 'bubble-user': message.sender === 'user' }]">
    <strong v-if="message.sender === 'user'">👧 你：</strong>
    <strong v-else>🤖 小智伴：</strong>
    {{ message.content }}
    
    <div v-if="message.actions" style="margin-top: 8px;">
      <span v-for="(action, index) in message.actions" :key="index" class="badge">
        {{ action }}
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { ChatMessage } from '@/types'

defineProps<{
  message: ChatMessage
}>()
</script>

<style scoped>
.chat-bubble {
  background: #f8fafc;
  border-radius: 24px;
  padding: 14px 18px;
  margin: 12px 0;
  border-left: 6px solid #3b82f6;
}

.bubble-user {
  background: #eef2ff;
  border-left-color: #f97316;
}

.badge {
  background: #eef2ff;
  color: #1e40af;
  padding: 6px 14px;
  border-radius: 40px;
  font-size: 0.8rem;
  font-weight: 500;
  display: inline-block;
  margin: 0 4px 0 0;
}
</style>
