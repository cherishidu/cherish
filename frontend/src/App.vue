<template>
  <div id="app">
    <RouterView />
  </div>
</template>

<script setup lang="ts">
import { RouterView } from 'vue-router'
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  background: #eef5ff;
  font-family: 'Segoe UI', 'Comic Neue', 'Segoe UI', Roboto, 'Helvetica Neue', sans-serif;
  min-height: 100vh;
}

html, body, #app {
  height: 100%;
}
</style>
