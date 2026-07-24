<template>
  <div class="translation-panel">
    <div class="panel-header">
      <h3><span class="icon">🌐</span> Chinese / English Translation</h3>
      <button class="btn-sm" @click="useOutput">Use Output</button>
    </div>

    <div class="translation-controls">
      <select v-model="direction" class="select">
        <option value="auto">Auto Detect → CN/EN</option>
        <option value="en-zh">English → 中文</option>
        <option value="zh-en">中文 → English</option>
      </select>
      <select v-model="preferredProvider" class="select">
        <option value="">Auto Fallback Chain</option>
        <option v-for="provider in providers" :key="provider.id" :value="provider.id">
          {{ provider.name }}
        </option>
      </select>
      <label class="checkbox-label">
        <input type="checkbox" v-model="preferBackend" />
        <span>Prefer backend proxy</span>
      </label>
    </div>

    <textarea v-model="text" class="translation-textarea" rows="4" placeholder="Text to translate..." />

    <div class="translation-actions">
      <button class="btn-primary" :disabled="!text || translating" @click="translateText">
        {{ translating ? 'Translating...' : 'Translate' }}
      </button>
      <button class="btn-sm" :disabled="!result" @click="applyToInput">Apply to Input</button>
      <button class="btn-sm" :disabled="!result" @click="applyToOutput">Apply to Output</button>
    </div>

    <div v-if="result" class="translation-result">
      <div class="result-meta">
        <span>{{ result.providerName }}</span>
        <span v-if="result.degraded" class="degraded">fallback/degraded</span>
      </div>
      <p>{{ result.text }}</p>
      <details>
        <summary>Attempts</summary>
        <ul>
          <li v-for="attempt in result.attempts" :key="attempt.provider + String(attempt.ok)">
            {{ attempt.ok ? '✅' : '❌' }} {{ attempt.provider }} <span v-if="attempt.error">- {{ attempt.error }}</span>
          </li>
        </ul>
      </details>
    </div>

    <div v-if="error" class="error-message">{{ error }}</div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useObfuscationStore } from '@stores/obfuscation'
import { apiService } from '@services/api'
import { translationService, type TranslationDirection, type TranslationProviderId, type TranslationResult } from '@services/translation'

const store = useObfuscationStore()
const text = ref('')
const direction = ref<TranslationDirection>('auto')
const preferredProvider = ref<TranslationProviderId | ''>('')
const preferBackend = ref(true)
const translating = ref(false)
const result = ref<TranslationResult | null>(null)
const error = ref('')
const providers = translationService.providers

function useOutput() {
  text.value = store.outputText || store.inputText
}

async function translateText() {
  translating.value = true
  error.value = ''
  try {
    result.value = preferBackend.value
      ? await apiService.translateText(text.value, direction.value, preferredProvider.value || undefined)
      : await translationService.translate({
          text: text.value,
          direction: direction.value,
          preferredProvider: preferredProvider.value || undefined
        })
  } catch (err) {
    error.value = err instanceof Error ? err.message : String(err)
  } finally {
    translating.value = false
  }
}

function applyToInput() {
  if (result.value) store.setInput(result.value.text)
}

function applyToOutput() {
  if (result.value) store.outputText = result.value.text
}
</script>

<style scoped>
.translation-panel {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
}

.panel-header,
.translation-actions,
.translation-controls {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 12px 20px;
}

.panel-header {
  justify-content: space-between;
  border-bottom: 1px solid var(--border);
  padding-top: 16px;
  padding-bottom: 16px;
}

.panel-header h3 {
  font-size: 1rem;
  font-weight: 600;
  color: var(--wood);
  display: flex;
  gap: 8px;
}

.translation-controls {
  flex-wrap: wrap;
}

.select {
  flex: 1;
  min-width: 180px;
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 4px;
  background: var(--bg);
  color: var(--text);
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-secondary);
  font-size: 0.82rem;
}

.translation-textarea {
  width: 100%;
  padding: 16px 20px;
  border: none;
  border-top: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
  outline: none;
  resize: vertical;
  background: var(--bg);
  color: var(--text);
  font-size: 0.9rem;
  line-height: 1.6;
}

.translation-actions {
  justify-content: flex-end;
}

.btn-sm,
.btn-primary {
  padding: 7px 12px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.8rem;
}

.btn-sm {
  border: 1px solid var(--border);
  background: transparent;
  color: var(--text-secondary);
}

.btn-primary {
  border: none;
  background: var(--wood);
  color: white;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.translation-result {
  margin: 0 20px 16px;
  padding: 12px;
  background: var(--bg);
  border-radius: 6px;
}

.result-meta {
  display: flex;
  justify-content: space-between;
  color: var(--text-secondary);
  font-size: 0.78rem;
  margin-bottom: 8px;
}

.degraded {
  color: var(--accent);
}

.translation-result p {
  white-space: pre-wrap;
}

.translation-result details {
  margin-top: 8px;
  color: var(--text-secondary);
  font-size: 0.78rem;
}

.error-message {
  margin: 0 20px 16px;
  color: var(--accent);
  font-size: 0.82rem;
}
</style>