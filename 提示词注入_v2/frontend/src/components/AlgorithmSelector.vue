<template>
  <div class="algorithm-selector">
    <div class="panel-header">
      <h3>
        <span class="icon">⚙️</span>
        算法选择
      </h3>
      <div class="actions">
        <button class="btn-sm" @click="selectAll" title="全选">全选</button>
        <button class="btn-sm" @click="clearAll" title="全不选">全不选</button>
      </div>
    </div>

    <div class="plugin-categories">
      <div v-for="category in categories" :key="category.name" class="category">
        <div class="category-header" @click="toggleCategory(category.name)">
          <span class="category-icon">{{ category.icon }}</span>
          <span class="category-name">{{ category.label }}</span>
          <span class="category-count">{{ getCategoryCount(category.name) }}</span>
          <span class="toggle-icon">{{ isExpanded(category.name) ? '▼' : '▶' }}</span>
        </div>
        <div v-show="isExpanded(category.name)" class="category-plugins">
          <div
            v-for="plugin in category.plugins"
            :key="plugin.id"
            class="plugin-item"
            :class="{ active: isSelected(plugin.id) }"
            @click="togglePlugin(plugin.id)"
          >
            <div class="plugin-checkbox">
              <span v-if="isSelected(plugin.id)" class="check">✓</span>
            </div>
            <div class="plugin-info">
              <span class="plugin-name">{{ plugin.name }}</span>
              <span class="plugin-desc">{{ plugin.description }}</span>
            </div>
            <div class="plugin-intensity">
              <span class="intensity-bar" :style="{ width: plugin.intensity * 100 + '%' }"></span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="controls">
      <div class="control-group">
        <label>强度</label>
        <div class="slider-container">
          <input
            type="range"
            min="0"
            max="100"
            v-model="store.intensity"
            class="slider"
          />
          <span class="slider-value">{{ store.intensity }}%</span>
        </div>
      </div>

      <div class="control-group">
        <label>目标模型</label>
        <select v-model="store.targetModel" class="select">
          <option value="gpt-4">GPT-4</option>
          <option value="gpt-4o">GPT-4o</option>
          <option value="claude-3.5-sonnet">Claude 3.5 Sonnet</option>
          <option value="claude-3-opus">Claude 3 Opus</option>
          <option value="gemini-pro">Gemini Pro</option>
          <option value="gemini-ultra">Gemini Ultra</option>
          <option value="llama-3-70b">Llama 3 70B</option>
          <option value="llama-3-8b">Llama 3 8B</option>
          <option value="mistral-large">Mistral Large</option>
          <option value="custom">Custom</option>
        </select>
      </div>

      <div class="control-group inline-controls">
        <label class="checkbox-label">
          <input type="checkbox" v-model="store.chainMode" />
          <span>链式模式</span>
        </label>
        <label class="checkbox-label">
          <input type="checkbox" v-model="store.useWorker" />
          <span>Web Worker</span>
        </label>
      </div>

      <div v-if="store.errorMessage" class="error-message">{{ store.errorMessage }}</div>

      <button
        class="btn-process"
        :disabled="!store.canProcess"
        @click="store.processText"
      >
        <span v-if="store.isProcessing" class="spinner"></span>
        <span v-else>🚀 处理</span>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useObfuscationStore } from '@stores/obfuscation'

const store = useObfuscationStore()

const expandedCategories = ref<Set<string>>(new Set(['visual', 'semantic', 'encoding', 'structural']))

const categories = computed(() => {
  const cats = new Map<string, { name: string; label: string; icon: string; plugins: any[] }>()
  
  for (const plugin of store.availablePlugins) {
    if (!cats.has(plugin.category)) {
      cats.set(plugin.category, {
        name: plugin.category,
        label: getCategoryLabel(plugin.category),
        icon: getCategoryIcon(plugin.category),
        plugins: []
      })
    }
    cats.get(plugin.category)!.plugins.push(plugin)
  }
  
  return Array.from(cats.values())
})

function getCategoryIcon(category: string): string {
  const icons: Record<string, string> = {
    visual: '👁️',
    semantic: '🧠',
    encoding: '🔐',
    structural: '🏗️'
  }
  return icons[category] || '⚡'
}

function getCategoryLabel(category: string): string {
  const labels: Record<string, string> = {
    visual: '视觉',
    semantic: '语义',
    encoding: '编码',
    structural: '结构'
  }
  return labels[category] || category
}

// 检测算法冲突
function detectPluginConflicts(pluginIds: string[]): string[] {
  const conflictGroups = [
    ['visual', 'homoglyph', 'case'], // 视觉类算法可能冲突
    ['synonym', 'insertion'], // 语义类算法可能冲突
    ['base64-nested', 'url-escape', 'html-entity', 'js-escape'], // 编码类算法可能冲突
    ['separator', 'token', 'markdown-comment', 'latex-text', 'xml-cdata', 'ascii-frame'] // 结构类算法可能冲突
  ]
  
  const conflicts: string[] = []
  
  for (const group of conflictGroups) {
    const selectedInGroup = pluginIds.filter(id => group.includes(id))
    if (selectedInGroup.length > 1) {
      // 获取插件名称用于显示
      const pluginNames = selectedInGroup.map(id => {
        const plugin = store.availablePlugins.find(p => p.id === id)
        return plugin?.name || id
      })
      conflicts.push(pluginNames.join(' + '))
    }
  }
  
  return conflicts
}

// 检查单个算法是否与其他已选算法冲突
function checkPluginConflict(pluginId: string): string | null {
  const conflicts = detectPluginConflicts([...store.selectedPlugins, pluginId])
  return conflicts.length > 0 ? conflicts[0] : null
}

function isSelected(pluginId: string): boolean {
  return store.selectedPlugins.includes(pluginId)
}

function togglePlugin(pluginId: string) {
  const conflict = checkPluginConflict(pluginId)
  if (conflict && !store.selectedPlugins.includes(pluginId)) {
    if (!confirm(`警告：选择此算法可能导致冲突！\n\n冲突组合：${conflict}\n\n是否继续选择？`)) {
      return
    }
  }
  store.togglePlugin(pluginId)
}

function selectAll() {
  const allPlugins = store.availablePlugins.map(p => p.id)
  const conflicts = detectPluginConflicts(allPlugins)
  
  if (conflicts.length > 0) {
    alert(`警告：检测到算法冲突！\n\n冲突组合：${conflicts.join('、')}\n\n建议不要同时使用这些算法，以免影响处理效果。`)
  }
  
  store.selectedPlugins = allPlugins
}

function clearAll() {
  store.selectedPlugins = []
}

function getCategoryCount(category: string): number {
  return store.availablePlugins.filter(p => p.category === category).length
}

function isExpanded(category: string): boolean {
  return expandedCategories.value.has(category)
}

function toggleCategory(category: string) {
  if (expandedCategories.value.has(category)) {
    expandedCategories.value.delete(category)
  } else {
    expandedCategories.value.add(category)
  }
}
</script>

<style scoped>
.algorithm-selector {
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

.plugin-categories {
  padding: 12px;
}

.category {
  margin-bottom: 8px;
}

.category-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.2s;
}

.category-header:hover {
  background: var(--wood-light);
}

.category-icon {
  font-size: 1rem;
}

.category-name {
  font-weight: 500;
  flex: 1;
}

.category-count {
  font-size: 0.75rem;
  color: var(--text-secondary);
  background: var(--bg);
  padding: 2px 8px;
  border-radius: 12px;
}

.toggle-icon {
  font-size: 0.7rem;
  color: var(--text-secondary);
}

.category-plugins {
  padding-left: 32px;
}

.plugin-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}

.plugin-item:hover {
  background: var(--wood-light);
}

.plugin-item.active {
  background: var(--wood-light);
}

.plugin-checkbox {
  width: 18px;
  height: 18px;
  border: 2px solid var(--border);
  border-radius: 3px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.plugin-item.active .plugin-checkbox {
  background: var(--wood);
  border-color: var(--wood);
}

.check {
  color: white;
  font-size: 0.7rem;
  font-weight: bold;
}

.plugin-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.plugin-name {
  font-size: 0.85rem;
  font-weight: 500;
}

.plugin-desc {
  font-size: 0.75rem;
  color: var(--text-secondary);
}

.plugin-intensity {
  width: 40px;
  height: 4px;
  background: var(--border);
  border-radius: 2px;
  overflow: hidden;
}

.intensity-bar {
  height: 100%;
  background: var(--wood);
  border-radius: 2px;
  transition: width 0.3s;
}

.controls {
  padding: 16px 20px;
  border-top: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.control-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.control-group label {
  font-size: 0.85rem;
  font-weight: 500;
  color: var(--text-secondary);
}

.slider-container {
  display: flex;
  align-items: center;
  gap: 12px;
}

.slider {
  flex: 1;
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

.slider-value {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--wood);
  min-width: 40px;
}

.select {
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 4px;
  background: var(--bg);
  color: var(--text);
  font-size: 0.85rem;
  outline: none;
}

.select:focus {
  border-color: var(--wood);
}

.inline-controls {
  flex-direction: row;
  flex-wrap: wrap;
  gap: 16px;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.error-message {
  padding: 10px 12px;
  border: 1px solid rgba(199, 91, 91, 0.35);
  background: rgba(199, 91, 91, 0.12);
  color: var(--accent);
  border-radius: 4px;
  font-size: 0.82rem;
}

.checkbox-label input {
  width: 16px;
  height: 16px;
  accent-color: var(--wood);
}

.btn-process {
  padding: 12px 24px;
  background: var(--wood);
  color: white;
  border: none;
  border-radius: 4px;
  font-size: 1rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.btn-process:hover:not(:disabled) {
  background: var(--wood-dark);
  transform: translateY(-1px);
}

.btn-process:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.spinner {
  width: 16px;
  height: 16px;
  border: 2px solid transparent;
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
@media (max-width: 768px) {
  .algorithm-selector {
    border-radius: 6px;
  }

  .panel-header {
    padding: 12px 16px;
  }

  .plugin-categories {
    padding: 8px;
  }

  .category-header {
    padding: 8px 10px;
  }

  .category-plugins {
    padding-left: 24px;
  }

  .plugin-item {
    padding: 6px 8px;
  }

  .controls {
    padding: 12px 16px;
    gap: 12px;
  }

  .inline-controls {
    gap: 12px;
  }

  .btn-process {
    padding: 10px 20px;
    font-size: 0.9rem;
  }
}
</style>