<template>
  <div class="algorithm-selector">
    <div class="panel-header">
      <h3>
        <span class="icon">⚙️</span>
        Algorithm Selection
      </h3>
      <div class="actions">
        <button class="btn-sm" @click="selectAll" title="Select All">All</button>
        <button class="btn-sm" @click="clearAll" title="Clear All">None</button>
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
        <label>Intensity</label>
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
        <label>Target Model</label>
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
          <span>Chain Mode</span>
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
        <span v-else>🚀 Process</span>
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
        label: plugin.category.charAt(0).toUpperCase() + plugin.category.slice(1),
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

function isSelected(pluginId: string): boolean {
  return store.selectedPlugins.includes(pluginId)
}

function togglePlugin(pluginId: string) {
  store.togglePlugin(pluginId)
}

function selectAll() {
  store.selectedPlugins = store.availablePlugins.map(p => p.id)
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
</style>