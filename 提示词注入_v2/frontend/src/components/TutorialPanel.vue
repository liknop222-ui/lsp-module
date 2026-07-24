<template>
  <div class="tutorial-panel">
    <div class="panel-header">
      <h3>
        <span class="icon">📚</span>
        使用教程
      </h3>
      <button class="btn-sm" @click="toggleTutorial">❓ 帮助</button>
    </div>

    <div v-if="showTutorial" class="tutorial-content">
      <div class="tutorial-step">
        <h4>1. 输入文本</h4>
        <p>在左侧输入框中输入要混淆的文本，或使用示例按钮加载示例。</p>
      </div>
      
      <div class="tutorial-step">
        <h4>2. 选择混淆算法</h4>
        <p>在算法选择器中勾选要使用的混淆算法，支持多选。</p>
      </div>
      
      <div class="tutorial-step">
        <h4>3. 翻译功能（可选）</h4>
        <p>如果需要将中文转换为英文进行提示词注入，可以使用翻译面板。</p>
        <ul>
          <li>选择翻译方向：自动检测、英文→中文、中文→英文</li>
          <li>点击"翻译"按钮进行翻译</li>
          <li>将结果应用到输入或输出</li>
        </ul>
      </div>
      
      <div class="tutorial-step">
        <h4>4. 查看结果</h4>
        <p>混淆后的文本将显示在输出面板，分析面板会显示安全评分和各项指标。</p>
      </div>
      
      <div class="tutorial-step">
        <h4>5. 使用模板</h4>
        <p>左侧模板面板提供了多种攻击模板，点击即可加载到输入框。</p>
      </div>

      <div class="tutorial-tip">
        <strong>提示：</strong> 翻译功能需要手动开启，避免对已经是英文的文本进行二次翻译浪费资源。
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const showTutorial = ref(false)

function toggleTutorial() {
  showTutorial.value = !showTutorial.value
}
</script>

<style scoped>
.tutorial-panel {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 24px;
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

.tutorial-content {
  padding: 20px;
}

.tutorial-step {
  margin-bottom: 20px;
}

.tutorial-step h4 {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--wood);
  margin-bottom: 8px;
}

.tutorial-step p {
  font-size: 0.85rem;
  color: var(--text-secondary);
  line-height: 1.5;
}

.tutorial-step ul {
  padding-left: 20px;
  margin-top: 8px;
}

.tutorial-step li {
  font-size: 0.8rem;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.tutorial-tip {
  padding: 12px;
  background: rgba(139, 107, 78, 0.1);
  border-radius: 6px;
  font-size: 0.85rem;
  color: var(--wood);
  border-left: 3px solid var(--wood);
}

@media (max-width: 768px) {
  .tutorial-panel {
    border-radius: 6px;
    margin-bottom: 16px;
  }

  .panel-header {
    padding: 12px 16px;
  }

  .tutorial-content {
    padding: 16px;
  }

  .tutorial-step {
    margin-bottom: 16px;
  }
}
</style>