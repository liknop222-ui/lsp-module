<template>
  <div class="app">
    <AppHeader />
    <main class="main-content">
      <router-view />
    </main>
    <AppFooter />
  </div>
</template>

<script setup lang="ts">
import AppHeader from './components/AppHeader.vue'
import AppFooter from './components/AppFooter.vue'
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

:root {
  --wood: #8B6F4E;
  --wood-dark: #5C4A35;
  --wood-light: #E8E0D8;
  --bg: #FDFCFB;
  --surface: #FFFFFF;
  --text: #1A1A1A;
  --text-secondary: #666666;
  --accent: #C75B5B;
  --success: #5B8C5A;
  --border: #E0D5C8;
  --modal-overlay: rgba(0,0,0,0.5);
}

[data-theme="dark"] {
  --bg: #1A1A1A;
  --surface: #2A2A2A;
  --text: #F0F0F0;
  --text-secondary: #999999;
  --border: #3A3A3A;
  --wood: #A08060;
  --wood-light: #3A3A3A;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  background: var(--bg);
  color: var(--text);
  line-height: 1.6;
  transition: all 0.3s ease;
}

.app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.main-content {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  padding: 40px;
  width: 100%;
}

@media (max-width: 768px) {
  .main-content {
    padding: 20px;
  }
}
</style>