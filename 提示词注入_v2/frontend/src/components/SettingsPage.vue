<template>
  <div class="settings-page">
    <div class="page-header">
      <h1>设置</h1>
      <p>配置提示词防护盾 v2</p>
    </div>

    <div class="settings-grid">
      <div class="settings-card">
        <h3>🎨 外观</h3>
        <div class="setting-item">
          <label>主题</label>
          <div class="theme-options">
            <button
              class="theme-btn"
              :class="{ active: theme === 'light' }"
              @click="setTheme('light')"
            >
              ☀️ Light
            </button>
            <button
              class="theme-btn"
              :class="{ active: theme === 'dark' }"
              @click="setTheme('dark')"
            >
              🌙 Dark
            </button>
            <button
              class="theme-btn"
              :class="{ active: theme === 'system' }"
              @click="setTheme('system')"
            >
              💻 System
            </button>
          </div>
        </div>
      </div>

      <div class="settings-card">
        <h3>🔒 安全</h3>
        <div class="setting-item">
          <label>自动检测威胁</label>
          <label class="toggle">
            <input type="checkbox" v-model="settings.autoDetect" />
            <span class="toggle-slider"></span>
          </label>
        </div>
        <div class="setting-item">
          <label>威胁阈值</label>
          <div class="slider-container">
            <input
              type="range"
              min="0"
              max="100"
              v-model="settings.threshold"
              class="slider"
            />
            <span>{{ settings.threshold }}%</span>
          </div>
        </div>
        <div class="setting-item">
          <label>记录所有请求</label>
          <label class="toggle">
            <input type="checkbox" v-model="settings.logRequests" />
            <span class="toggle-slider"></span>
          </label>
        </div>
      </div>

      <div class="settings-card">
        <h3>⚙️ 处理</h3>
        <div class="setting-item">
          <label>默认强度</label>
          <div class="slider-container">
            <input
              type="range"
              min="0"
              max="100"
              v-model="settings.defaultIntensity"
              class="slider"
            />
            <span>{{ settings.defaultIntensity }}%</span>
          </div>
        </div>
        <div class="setting-item">
          <label>默认链式模式</label>
          <label class="toggle">
            <input type="checkbox" v-model="settings.chainMode" />
            <span class="toggle-slider"></span>
          </label>
        </div>
        <div class="setting-item">
          <label>最大插件数</label>
          <input type="number" v-model="settings.maxPlugins" min="1" max="10" />
        </div>
      </div>

      <div class="settings-card">
        <h3>🔔 通知</h3>
        <div class="setting-item">
          <label>邮件提醒</label>
          <label class="toggle">
            <input type="checkbox" v-model="settings.emailAlerts" />
            <span class="toggle-slider"></span>
          </label>
        </div>
        <div class="setting-item">
          <label>Webhook URL</label>
          <input
            type="url"
            v-model="settings.webhookUrl"
            placeholder="https://..."
          />
        </div>
      </div>

      <div class="settings-card">
        <h3>📊 API</h3>
        <div class="setting-item">
          <label>API 密钥</label>
          <div class="api-key">
            <input
              type="password"
              :value="settings.apiKey"
              readonly
            />
            <button class="btn-copy" @click="copyApiKey">复制</button>
            <button class="btn-regenerate" @click="regenerateApiKey">重新生成</button>
          </div>
        </div>
        <div class="setting-item">
          <label>速率限制 (请求/分钟)</label>
          <input type="number" v-model="settings.rateLimit" min="10" max="1000" />
        </div>
      </div>

      <div class="settings-card danger">
        <h3>⚠️ 危险区域</h3>
        <div class="setting-item">
          <label>清除所有历史</label>
          <button class="btn-danger" @click="clearHistory">清除历史</button>
        </div>
        <div class="setting-item">
          <label>重置所有设置</label>
          <button class="btn-danger" @click="resetSettings">重置</button>
        </div>
        <div class="setting-item">
          <label>删除账户</label>
          <button class="btn-danger" @click="deleteAccount">删除</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'

const theme = ref('system')
const settings = ref({
  autoDetect: true,
  threshold: 75,
  logRequests: true,
  defaultIntensity: 85,
  chainMode: false,
  maxPlugins: 5,
  emailAlerts: false,
  webhookUrl: '',
  apiKey: 'sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx',
  rateLimit: 60
})

function setTheme(newTheme: string) {
  theme.value = newTheme
  if (newTheme === 'system') {
    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches
    document.documentElement.setAttribute('data-theme', prefersDark ? 'dark' : 'light')
  } else {
    document.documentElement.setAttribute('data-theme', newTheme)
  }
  localStorage.setItem('theme', newTheme)
}

function copyApiKey() {
  navigator.clipboard.writeText(settings.value.apiKey)
  alert('API 密钥已复制！')
}

function regenerateApiKey() {
  if (confirm('确定吗？这将使您当前的API密钥失效。')) {
    settings.value.apiKey = 'sk-' + Math.random().toString(36).substring(2, 15)
  }
}

function clearHistory() {
  if (confirm('确定吗？这将删除您的所有历史记录。')) {
    localStorage.removeItem('obfuscation_history')
    alert('历史记录已清除！')
  }
}

function resetSettings() {
  if (confirm('确定吗？这将重置所有设置为默认值。')) {
    settings.value = {
      autoDetect: true,
      threshold: 75,
      logRequests: true,
      defaultIntensity: 85,
      chainMode: false,
      maxPlugins: 5,
      emailAlerts: false,
      webhookUrl: '',
      apiKey: 'sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx',
      rateLimit: 60
    }
    alert('设置已重置！')
  }
}

function deleteAccount() {
  if (confirm('确定吗？此操作无法撤销。')) {
    alert('账户删除请求已提交。请检查您的邮箱以确认。')
  }
}

onMounted(() => {
  const saved = localStorage.getItem('theme')
  if (saved) {
    theme.value = saved
    setTheme(saved)
  }
})
</script>

<style scoped>
.settings-page {
  padding: 40px;
}

.page-header {
  margin-bottom: 32px;
}

.page-header h1 {
  font-size: 2rem;
  font-weight: 700;
  color: var(--wood);
  margin-bottom: 8px;
}

.page-header p {
  color: var(--text-secondary);
}

.settings-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(400px, 1fr));
  gap: 24px;
}

.settings-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 24px;
}

.settings-card h3 {
  font-size: 1.1rem;
  font-weight: 600;
  color: var(--wood);
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border);
}

.setting-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid var(--border);
}

.setting-item:last-child {
  border-bottom: none;
}

.setting-item label {
  font-size: 0.9rem;
  font-weight: 500;
  color: var(--text);
}

.theme-options {
  display: flex;
  gap: 8px;
}

.theme-btn {
  padding: 8px 16px;
  border: 1px solid var(--border);
  background: transparent;
  color: var(--text-secondary);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 0.85rem;
}

.theme-btn:hover {
  border-color: var(--wood);
  color: var(--wood);
}

.theme-btn.active {
  background: var(--wood);
  color: white;
  border-color: var(--wood);
}

.toggle {
  position: relative;
  display: inline-block;
  width: 48px;
  height: 24px;
}

.toggle input {
  opacity: 0;
  width: 0;
  height: 0;
}

.toggle-slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: var(--border);
  border-radius: 24px;
  transition: 0.3s;
}

.toggle-slider:before {
  position: absolute;
  content: "";
  height: 18px;
  width: 18px;
  left: 3px;
  bottom: 3px;
  background: white;
  border-radius: 50%;
  transition: 0.3s;
}

.toggle input:checked + .toggle-slider {
  background: var(--wood);
}

.toggle input:checked + .toggle-slider:before {
  transform: translateX(24px);
}

.slider-container {
  display: flex;
  align-items: center;
  gap: 12px;
}

.slider {
  width: 120px;
  -webkit-appearance: none;
  appearance: none;
  height: 6px;
  background: var(--border);
  border-radius: 3px;
  outline: none;
}

.slider::-webkit-slider-thumb {
  -webkit-appearance: none;
  appearance: none;
  width: 18px;
  height: 18px;
  background: var(--wood);
  border-radius: 50%;
  cursor: pointer;
}

input[type="number"],
input[type="url"],
input[type="password"] {
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 4px;
  background: var(--bg);
  color: var(--text);
  font-size: 0.85rem;
  outline: none;
  width: 120px;
}

input[type="url"] {
  width: 200px;
}

.api-key {
  display: flex;
  gap: 8px;
  align-items: center;
}

.api-key input {
  width: 200px;
}

.btn-copy,
.btn-regenerate {
  padding: 6px 12px;
  border: 1px solid var(--border);
  background: transparent;
  color: var(--text-secondary);
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.8rem;
  transition: all 0.2s;
}

.btn-copy:hover,
.btn-regenerate:hover {
  border-color: var(--wood);
  color: var(--wood);
}

.btn-danger {
  padding: 8px 16px;
  background: var(--accent);
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.85rem;
  transition: all 0.2s;
}

.btn-danger:hover {
  background: #8B0000;
}

.settings-card.danger h3 {
  color: var(--accent);
}

@media (max-width: 768px) {
  .settings-grid {
    grid-template-columns: 1fr;
  }
}
</style>