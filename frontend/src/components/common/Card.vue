<template>
  <div class="card">
    <div class="card-title">{{ title }}</div>
    <slot />
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
}>()
</script>

<style scoped>
.card {
  background: #ffffff;
  border-radius: 32px;
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.03), 0 1px 3px rgba(0, 0, 0, 0.05);
  padding: 20px 24px;
  margin-bottom: 24px;
  border: 1px solid #eef2f8;
}

.card-title {
  font-size: 1.4rem;
  font-weight: 700;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  color: #0f2b3d;
  border-left: 5px solid #3b82f6;
  padding-left: 16px;
}
</style>
