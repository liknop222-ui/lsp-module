<template>
  <header class="header">
    <div class="logo">
      <span class="logo-text">提示词</span>
      <span class="logo-highlight">防护盾</span>
      <span class="version">v2</span>
    </div>
    <nav class="nav">
      <router-link to="/" class="nav-link" active-class="active">工作区</router-link>
      <router-link to="/templates" class="nav-link" active-class="active">模板库</router-link>
      <router-link to="/dashboard" class="nav-link" active-class="active">仪表板</router-link>
      <router-link to="/settings" class="nav-link" active-class="active">设置</router-link>
    </nav>
    <div class="controls">
      <button class="btn-icon" @click="toggleTheme" :title="isDark ? '浅色模式' : '深色模式'">
        {{ isDark ? '☀️' : '🌙' }}
      </button>
      <button class="btn-icon" @click="clearAll" title="清除全部">
        ✕
      </button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useObfuscationStore } from '@stores/obfuscation'

const store = useObfuscationStore()
const isDark = ref(false)

function toggleTheme() {
  isDark.value = !isDark.value
  document.documentElement.setAttribute('data-theme', isDark.value ? 'dark' : 'light')
  localStorage.setItem('theme', isDark.value ? 'dark' : 'light')
}

function clearAll() {
  store.clearHistory()
}

onMounted(() => {
  const saved = localStorage.getItem('theme')
  const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches
  isDark.value = saved === 'dark' || (!saved && prefersDark)
  document.documentElement.setAttribute('data-theme', isDark.value ? 'dark' : 'light')
})
</script>

<style scoped>
.header {
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  padding: 16px 40px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: sticky;
  top: 0;
  z-index: 100;
  backdrop-filter: blur(10px);
}

.logo {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.logo-text {
  font-size: 1.5rem;
  font-weight: 300;
  color: var(--wood);
  letter-spacing: -0.5px;
}

.logo-highlight {
  font-size: 1.5rem;
  font-weight: 600;
  color: var(--wood);
}

.version {
  font-size: 0.75rem;
  color: var(--text-secondary);
  background: var(--wood-light);
  padding: 2px 8px;
  border-radius: 12px;
  margin-left: 4px;
}

.nav {
  display: flex;
  gap: 8px;
}

.nav-link {
  padding: 8px 16px;
  border-radius: 4px;
  text-decoration: none;
  color: var(--text-secondary);
  font-size: 0.9rem;
  transition: all 0.2s;
}

.nav-link:hover {
  background: var(--wood-light);
  color: var(--wood);
}

.nav-link.active {
  background: var(--wood);
  color: white;
}

.controls {
  display: flex;
  gap: 8px;
}

.btn-icon {
  width: 40px;
  height: 40px;
  border: 1px solid var(--border);
  background: transparent;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  color: var(--text-secondary);
  border-radius: 4px;
  font-size: 1rem;
}

.btn-icon:hover {
  border-color: var(--wood);
  color: var(--wood);
  background: var(--wood-light);
}

@media (max-width: 768px) {
  .header {
    padding: 12px 16px;
    flex-wrap: wrap;
    gap: 8px;
  }

  .nav {
    order: 3;
    width: 100%;
    justify-content: space-around;
    gap: 4px;
  }

  .nav-link {
    padding: 6px 8px;
    font-size: 0.8rem;
    text-align: center;
    flex: 1;
    min-width: 0;
  }

  .controls {
    order: 2;
    margin-left: auto;
  }

  .logo {
    order: 1;
  }
}
</style>