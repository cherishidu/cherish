<template>
  <div class="progress-bar">
    <div class="progress-fill" :style="{ width: percentage + '%' }"></div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  percentage: number
}>()
</script>

<style scoped>
.progress-bar {
  background: #e2e8f0;
  border-radius: 20px;
  height: 8px;
  overflow: hidden;
  margin: 8px 0;
}

.progress-fill {
  background: #3b82f6;
  height: 100%;
  border-radius: 20px;
  transition: width 0.3s;
}
</style>
