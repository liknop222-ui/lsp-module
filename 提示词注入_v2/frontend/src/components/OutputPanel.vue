<template>
  <div class="output-panel">
    <div class="panel-header">
      <h3>
        <span class="icon">📤</span>
        输出
      </h3>
      <div class="actions">
        <button class="btn-sm" @click="copyOutput" title="复制到剪贴板">
          {{ copied ? '✓ 已复制' : '📋 复制' }}
        </button>
        <button class="btn-sm" @click="store.decodeOutput" title="解码">↩️ 解码</button>
        <button class="btn-sm" @click="downloadOutput" title="下载文件">⬇️ 下载</button>
        <button class="btn-sm" @click="shareOutput" title="分享分析">🔗 分享</button>
      </div>
    </div>
    <textarea
      v-model="store.outputText"
      class="output-textarea"
      readonly
      rows="8"
      placeholder="混淆后的文本将显示在这里..."
    />
    <div class="output-stats">
      <span>{{ outputCharCount }} 字符</span>
      <span>{{ outputWordCount }} 词</span>
      <span v-if="store.lastResult" class="processing-time">
        ⏱️ {{ store.lastResult.metadata.processingTime.toFixed(2) }}ms
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useObfuscationStore } from '@stores/obfuscation'

const store = useObfuscationStore()
const copied = ref(false)

const outputCharCount = computed(() => store.outputText.length)
const outputWordCount = computed(() => store.outputText.trim().split(/\s+/).filter(Boolean).length)

async function copyOutput() {
  try {
    await navigator.clipboard.writeText(store.outputText)
    copied.value = true
    setTimeout(() => copied.value = false, 2000)
  } catch {
    console.warn('Clipboard access denied')
  }
}

function downloadOutput() {
  const blob = new Blob([store.outputText], { type: 'text/plain' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `obfuscated_${Date.now()}.txt`
  a.click()
  URL.revokeObjectURL(url)
}

async function shareOutput() {
  if (!store.outputText) return
  const payload = {
    text: store.outputText,
    pipeline: store.lastResult?.pipeline ?? [],
    analysis: store.lastResult?.analysis ?? null
  }
  const encoded = btoa(unescape(encodeURIComponent(JSON.stringify(payload))))
  const url = `${window.location.origin}${window.location.pathname}#share=${encoded}`
  try {
    await navigator.clipboard.writeText(url)
    alert('可分享的分析链接已复制到剪贴板！')
  } catch {
    console.warn('Clipboard access denied')
  }
}
</script>

<style scoped>
.output-panel {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--border);
}

.panel-header h3 {
  font-size: 1rem;
  font-weight: 600;
  color: var(--wood);
  display: flex;
  align-items: center;
  gap: 8px;
}

.icon {
  font-size: 1.2rem;
}

.actions {
  display: flex;
  gap: 8px;
}

.btn-sm {
  padding: 6px 12px;
  border: 1px solid var(--border);
  background: transparent;
  color: var(--text-secondary);
  font-size: 0.8rem;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}

.btn-sm:hover {
  border-color: var(--wood);
  color: var(--wood);
  background: var(--wood-light);
}

.output-textarea {
  width: 100%;
  padding: 20px;
  border: none;
  outline: none;
  resize: vertical;
  font-family: 'SF Mono', 'Fira Code', monospace;
  font-size: 0.9rem;
  line-height: 1.6;
  background: var(--bg);
  color: var(--text);
  min-height: 200px;
}

.output-textarea::placeholder {
  color: var(--text-secondary);
  opacity: 0.5;
}

.output-stats {
  display: flex;
  gap: 16px;
  padding: 12px 20px;
  border-top: 1px solid var(--border);
  font-size: 0.8rem;
  color: var(--text-secondary);
}

.processing-time {
  margin-left: auto;
  color: var(--wood);
}
@media (max-width: 768px) {
  .output-panel {
    border-radius: 6px;
  }

  .panel-header {
    padding: 12px 16px;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .actions {
    width: 100%;
    justify-content: space-between;
  }

  .btn-sm {
    flex: 1;
    text-align: center;
    padding: 8px 12px;
  }

  .output-textarea {
    padding: 16px;
    min-height: 150px;
    font-size: 0.85rem;
  }

  .output-stats {
    padding: 8px 16px;
    justify-content: space-between;
    font-size: 0.75rem;
  }
}
</style>