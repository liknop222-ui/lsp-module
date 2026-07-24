<template>
  <div class="workspace">
    <div class="workspace-grid">
      <!-- Left Sidebar: Templates -->
      <TemplatePanel />
      
      <!-- Center: Main Workspace -->
      <div class="main-workspace">
        <InputPanel />
        <AlgorithmSelector />
        <BatchPanel />
        <TranslationPanel />
        <OutputPanel />
      </div>
      
      <!-- Right Sidebar: Analysis -->
      <AnalysisPanel />
    </div>
  </div>
</template>

<script setup lang="ts">
import TemplatePanel from './TemplatePanel.vue'
import InputPanel from './InputPanel.vue'
import AlgorithmSelector from './AlgorithmSelector.vue'
import BatchPanel from './BatchPanel.vue'
import TranslationPanel from './TranslationPanel.vue'
import OutputPanel from './OutputPanel.vue'
import AnalysisPanel from './AnalysisPanel.vue'
</script>

<style scoped>
.workspace {
  width: 100%;
}

.workspace-grid {
  display: grid;
  grid-template-columns: 280px 1fr 320px;
  gap: 24px;
  align-items: start;
}

.main-workspace {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

@media (max-width: 1200px) {
  .workspace-grid {
    grid-template-columns: 1fr;
  }
}
</style>