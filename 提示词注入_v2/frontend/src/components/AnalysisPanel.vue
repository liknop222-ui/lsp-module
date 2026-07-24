<template>
  <div class="analysis-panel">
    <div class="panel-header">
      <h3>
        <span class="icon">📊</span>
        分析
      </h3>
    </div>

    <div v-if="store.lastResult" class="analysis-content">
      <!-- Security Score -->
      <div class="score-card">
        <div class="score-value" :class="scoreClass">
          {{ store.securityScore }}
        </div>
        <div class="score-label">安全评分</div>
        <div class="score-bar">
          <div class="score-fill" :style="{ width: store.securityScore + '%' }" :class="scoreClass"></div>
        </div>
      </div>

      <!-- Metrics Grid -->
      <div class="metrics-grid">
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.entropy }}</span>
          <span class="metric-label">熵</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.uniqueChars }}</span>
          <span class="metric-label">唯一字符</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.invisibleChars }}</span>
          <span class="metric-label">不可见字符</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.homoglyphs }}</span>
          <span class="metric-label">同形异义词</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ (store.lastResult.analysis.estimatedBypassRate * 100).toFixed(1) }}%</span>
          <span class="metric-label">绕过率</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.semanticIntegrity }}%</span>
          <span class="metric-label">语义完整性</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.readability }}%</span>
          <span class="metric-label">可读性</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.threatScore }}</span>
          <span class="metric-label">威胁评分</span>
        </div>
        <div class="metric">
          <span class="metric-value">{{ store.lastResult.analysis.encodedSegments }}</span>
          <span class="metric-label">编码段</span>
        </div>
      </div>

      <!-- Detectability -->
      <div class="detectability">
        <span class="detect-label">可检测性:</span>
        <span class="detect-value" :class="detectClass">
          {{ store.lastResult.analysis.detectability.toUpperCase() }}
        </span>
      </div>

      <!-- Recommendations -->
      <div class="recommendations">
        <h4>建议</h4>
        <ul>
          <li v-for="item in store.lastResult.analysis.recommendations" :key="item">{{ item }}</li>
        </ul>
      </div>

      <!-- Pipeline -->
      <div class="pipeline">
        <h4>处理流水线</h4>
        <div class="pipeline-tags">
          <span v-for="plugin in store.lastResult.pipeline" :key="plugin" class="pipeline-tag">
            {{ plugin }}
          </span>
        </div>
      </div>

      <!-- Metadata -->
      <div class="metadata">
        <div class="meta-item">
          <span>处理时间:</span>
          <span>{{ store.lastResult.metadata.processingTime.toFixed(2) }}ms</span>
        </div>
        <div class="meta-item">
          <span>链式模式:</span>
          <span>{{ store.lastResult.metadata.chainMode ? 'On' : 'Off' }}</span>
        </div>
      </div>
    </div>

    <div v-else class="empty-state">
      <span class="empty-icon">📈</span>
      <p>处理文本以查看分析</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useObfuscationStore } from '@stores/obfuscation'

const store = useObfuscationStore()

const scoreClass = computed(() => {
  const score = store.securityScore
  if (score >= 80) return 'critical'
  if (score >= 60) return 'high'
  if (score >= 40) return 'medium'
  return 'low'
})

const detectClass = computed(() => {
  const d = store.lastResult?.analysis.detectability
  if (d === 'critical') return 'critical'
  if (d === 'high') return 'high'
  if (d === 'medium') return 'medium'
  return 'low'
})
</script>

<style scoped>
.analysis-panel {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
  position: sticky;
  top: 80px;
}

.panel-header {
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

.analysis-content {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.score-card {
  text-align: center;
  padding: 20px;
  background: var(--bg);
  border-radius: 8px;
}

.score-value {
  font-size: 3rem;
  font-weight: 700;
  line-height: 1;
}

.score-value.low { color: var(--success); }
.score-value.medium { color: #D4A017; }
.score-value.high { color: var(--accent); }
.score-value.critical { color: #8B0000; }

.score-label {
  font-size: 0.85rem;
  color: var(--text-secondary);
  margin-top: 8px;
}

.score-bar {
  height: 6px;
  background: var(--border);
  border-radius: 3px;
  margin-top: 12px;
  overflow: hidden;
}

.score-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.5s ease;
}

.score-fill.low { background: var(--success); }
.score-fill.medium { background: #D4A017; }
.score-fill.high { background: var(--accent); }
.score-fill.critical { background: #8B0000; }

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.metric {
  text-align: center;
  padding: 12px;
  background: var(--bg);
  border-radius: 6px;
}

.metric-value {
  display: block;
  font-size: 1.2rem;
  font-weight: 600;
  color: var(--wood);
}

.metric-label {
  font-size: 0.75rem;
  color: var(--text-secondary);
  margin-top: 4px;
}

.detectability {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px;
  background: var(--bg);
  border-radius: 6px;
}

.detect-label {
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.detect-value {
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 0.8rem;
}

.detect-value.low {
  background: rgba(91, 140, 90, 0.2);
  color: var(--success);
}

.detect-value.medium {
  background: rgba(212, 160, 23, 0.2);
  color: #D4A017;
}

.detect-value.high {
  background: rgba(199, 91, 91, 0.2);
  color: var(--accent);
}

.detect-value.critical {
  background: rgba(139, 0, 0, 0.2);
  color: #8B0000;
}

.pipeline h4,
.recommendations h4 {
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.recommendations {
  padding: 12px;
  background: var(--bg);
  border-radius: 6px;
}

.recommendations ul {
  padding-left: 18px;
  color: var(--text-secondary);
  font-size: 0.78rem;
}

.recommendations li + li {
  margin-top: 6px;
}

.pipeline-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pipeline-tag {
  padding: 4px 10px;
  background: var(--wood-light);
  color: var(--wood);
  border-radius: 12px;
  font-size: 0.75rem;
  font-weight: 500;
}

.metadata {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.meta-item {
  display: flex;
  justify-content: space-between;
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.empty-state {
  padding: 40px 20px;
  text-align: center;
  color: var(--text-secondary);
}

.empty-icon {
  font-size: 3rem;
  display: block;
  margin-bottom: 12px;
}
@media (max-width: 768px) {
  .analysis-panel {
    border-radius: 6px;
    position: static;
  }

  .analysis-content {
    padding: 16px;
    gap: 16px;
  }

  .score-card {
    padding: 16px;
  }

  .score-value {
    font-size: 2.5rem;
  }

  .metrics-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 8px;
  }

  .metric {
    padding: 8px;
  }

  .metric-value {
    font-size: 1rem;
  }

  .detectability,
  .recommendations,
  .pipeline,
  .metadata {
    padding: 8px;
  }

  .pipeline-tags {
    gap: 4px;
  }

  .pipeline-tag {
    font-size: 0.7rem;
    padding: 3px 8px;
  }

  .empty-state {
    padding: 30px 16px;
  }

  .empty-icon {
    font-size: 2.5rem;
  }
}
</style>