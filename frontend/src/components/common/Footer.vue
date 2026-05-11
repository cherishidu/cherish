<template>
  <footer class="footer">
    {{ text }}
  </footer>
</template>

<script setup lang="ts">
defineProps<{
  text: string
}>()
</script>

<style scoped>
.footer {
  text-align: center;
  font-size: 0.75rem;
  color: #8ba0bc;
  padding: 20px;
  border-top: 1px solid #ecf3f9;
  background: #ffffff;
}
</style>
