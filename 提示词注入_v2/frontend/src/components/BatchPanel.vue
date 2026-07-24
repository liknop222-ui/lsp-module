<template>
  <div class="batch-panel">
    <div class="panel-header">
      <h3><span class="icon">📦</span> 批处理</h3>
      <button class="btn-sm" @click="fillFromInput">使用输入</button>
    </div>
    <textarea
      v-model="batchText"
      class="batch-textarea"
      rows="5"
      placeholder="粘贴多个提示。用空行或包含---的行分隔项目"
    />
    <div class="batch-actions">
      <span>{{ itemCount }} 项目</span>
      <button class="btn-sm" :disabled="!itemCount || store.isProcessing" @click="store.processBatch(batchText)">
        {{ store.isProcessing ? '处理中...' : '运行批处理' }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useObfuscationStore } from '@stores/obfuscation'

const store = useObfuscationStore()
const batchText = ref('')

const itemCount = computed(() => batchText.value.split(/\n---\n|\n\n+/).map(item => item.trim()).filter(Boolean).length)

function fillFromInput() {
  batchText.value = store.inputText
}
</script>

<style scoped>
.batch-panel {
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

.batch-textarea {
  width: 100%;
  padding: 16px 20px;
  border: none;
  outline: none;
  resize: vertical;
  font-family: 'SF Mono', 'Fira Code', monospace;
  font-size: 0.86rem;
  line-height: 1.6;
  background: var(--bg);
  color: var(--text);
}

.batch-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  border-top: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: 0.82rem;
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

.btn-sm:hover:not(:disabled) {
  border-color: var(--wood);
  color: var(--wood);
  background: var(--wood-light);
}

.btn-sm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
@media (max-width: 768px) {
  .batch-panel {
    border-radius: 6px;
  }

  .panel-header {
    padding: 12px 16px;
  }

  .batch-textarea {
    padding: 12px 16px;
    font-size: 0.8rem;
  }

  .batch-actions {
    padding: 8px 16px;
    font-size: 0.75rem;
  }
}
</style>