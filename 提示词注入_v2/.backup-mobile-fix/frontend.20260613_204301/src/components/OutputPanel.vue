<template>
  <div class="output-panel">
    <div class="panel-header">
      <h3>
        <span class="icon">📤</span>
        Output
      </h3>
      <div class="actions">
        <button class="btn-sm" @click="copyOutput" title="Copy">
          {{ copied ? '✓ Copied' : '📋 Copy' }}
        </button>
        <button class="btn-sm" @click="store.decodeOutput" title="Decode">↩️ Decode</button>
        <button class="btn-sm" @click="downloadOutput" title="Download">⬇️ Download</button>
        <button class="btn-sm" @click="shareOutput" title="Share">🔗 Share</button>
      </div>
    </div>
    <textarea
      v-model="store.outputText"
      class="output-textarea"
      readonly
      rows="8"
      placeholder="Obfuscated text will appear here..."
    />
    <div class="output-stats">
      <span>{{ outputCharCount }} chars</span>
      <span>{{ outputWordCount }} words</span>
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
    alert('Shareable analysis link copied to clipboard!')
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
</style>