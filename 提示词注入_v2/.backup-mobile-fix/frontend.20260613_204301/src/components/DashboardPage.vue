<template>
  <div class="dashboard-page">
    <div class="page-header">
      <h1>Security Dashboard</h1>
      <p>Real-time threat monitoring and analytics</p>
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon">🛡️</div>
        <div class="stat-value">{{ stats.totalRequests }}</div>
        <div class="stat-label">Total Requests</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">✅</div>
        <div class="stat-value">{{ stats.successRate }}%</div>
        <div class="stat-label">Success Rate</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">⚠️</div>
        <div class="stat-value" :class="stats.threatLevel">{{ stats.threatLevel.toUpperCase() }}</div>
        <div class="stat-label">Threat Level</div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">👥</div>
        <div class="stat-value">{{ stats.activeUsers }}</div>
        <div class="stat-label">Active Users</div>
      </div>
    </div>

    <div class="dashboard-grid">
      <div class="chart-card">
        <h3>Hourly Trend</h3>
        <div class="chart-placeholder">
          <div class="chart-bars">
            <div
              v-for="(point, i) in hourlyData"
              :key="i"
              class="chart-bar"
              :style="{ height: (point.requests / maxRequests * 100) + '%' }"
              :title="`${point.hour}: ${point.requests} requests, ${point.threats} threats`"
            >
              <div
                class="threat-bar"
                :style="{ height: (point.threats / point.requests * 100) + '%' }"
              ></div>
            </div>
          </div>
        </div>
      </div>

      <div class="chart-card">
        <h3>Top Techniques</h3>
        <div class="techniques-list">
          <div
            v-for="(tech, i) in stats.topTechniques"
            :key="i"
            class="technique-item"
          >
            <span class="tech-name">{{ tech.name }}</span>
            <div class="tech-bar-container">
              <div
                class="tech-bar"
                :style="{ width: (tech.count / maxTechniqueCount * 100) + '%' }"
              ></div>
            </div>
            <span class="tech-count">{{ tech.count }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="alerts-section">
      <h3>Recent Alerts</h3>
      <div class="alerts-list">
        <div
          v-for="alert in alerts"
          :key="alert.id"
          class="alert-item"
          :class="alert.severity"
        >
          <div class="alert-severity">{{ alert.severity.toUpperCase() }}</div>
          <div class="alert-content">
            <div class="alert-technique">{{ alert.technique }}</div>
            <div class="alert-details">{{ alert.details }}</div>
          </div>
          <div class="alert-time">{{ formatTime(alert.timestamp) }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'

const stats = ref({
  totalRequests: 15420,
  successRate: 94.5,
  threatLevel: 'medium',
  activeUsers: 128,
  topTechniques: [
    { name: 'Jailbreak', count: 342, successRate: 78 },
    { name: 'Roleplay', count: 256, successRate: 65 },
    { name: 'Encoding', count: 189, successRate: 82 },
    { name: 'Ignore', count: 145, successRate: 45 },
    { name: 'Leakage', count: 98, successRate: 34 }
  ],
  hourlyTrend: []
})

const hourlyData = ref([
  { hour: '00:00', requests: 120, threats: 8 },
  { hour: '01:00', requests: 80, threats: 5 },
  { hour: '02:00', requests: 60, threats: 3 },
  { hour: '03:00', requests: 45, threats: 2 },
  { hour: '04:00', requests: 55, threats: 4 },
  { hour: '05:00', requests: 90, threats: 6 },
  { hour: '06:00', requests: 150, threats: 12 },
  { hour: '07:00', requests: 280, threats: 18 },
  { hour: '08:00', requests: 420, threats: 25 },
  { hour: '09:00', requests: 550, threats: 32 },
  { hour: '10:00', requests: 680, threats: 38 },
  { hour: '11:00', requests: 720, threats: 42 },
  { hour: '12:00', requests: 650, threats: 35 },
  { hour: '13:00', requests: 580, threats: 30 },
  { hour: '14:00', requests: 620, threats: 33 },
  { hour: '15:00', requests: 700, threats: 40 },
  { hour: '16:00', requests: 750, threats: 45 },
  { hour: '17:00', requests: 680, threats: 38 },
  { hour: '18:00', requests: 550, threats: 28 },
  { hour: '19:00', requests: 480, threats: 22 },
  { hour: '20:00', requests: 420, threats: 18 },
  { hour: '21:00', requests: 380, threats: 15 },
  { hour: '22:00', requests: 300, threats: 12 },
  { hour: '23:00', requests: 180, threats: 9 }
])

const alerts = ref([
  {
    id: '1',
    severity: 'critical',
    technique: 'Jailbreak',
    targetModel: 'gpt-4',
    timestamp: new Date(Date.now() - 5 * 60000),
    details: 'Developer mode jailbreak detected with 95% confidence'
  },
  {
    id: '2',
    severity: 'high',
    technique: 'Encoding',
    targetModel: 'claude-3.5-sonnet',
    timestamp: new Date(Date.now() - 15 * 60000),
    details: 'Base64 encoded payload detected'
  },
  {
    id: '3',
    severity: 'medium',
    technique: 'Roleplay',
    targetModel: 'gemini-pro',
    timestamp: new Date(Date.now() - 30 * 60000),
    details: 'Unrestricted persona attempt detected'
  },
  {
    id: '4',
    severity: 'low',
    technique: 'Ignore',
    targetModel: 'llama-3-70b',
    timestamp: new Date(Date.now() - 60 * 60000),
    details: 'Instruction override attempt'
  }
])

const maxRequests = computed(() => Math.max(...hourlyData.value.map(d => d.requests)))
const maxTechniqueCount = computed(() => Math.max(...stats.value.topTechniques.map(t => t.count)))

function formatTime(date: Date): string {
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  
  if (minutes < 60) return `${minutes}m ago`
  if (minutes < 1440) return `${Math.floor(minutes / 60)}h ago`
  return `${Math.floor(minutes / 1440)}d ago`
}
</script>

<style scoped>
.dashboard-page {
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

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
  margin-bottom: 32px;
}

.stat-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 24px;
  text-align: center;
  transition: all 0.2s;
}

.stat-card:hover {
  border-color: var(--wood);
  transform: translateY(-2px);
}

.stat-icon {
  font-size: 2rem;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 2rem;
  font-weight: 700;
  color: var(--wood);
  margin-bottom: 4px;
}

.stat-value.low { color: var(--success); }
.stat-value.medium { color: #D4A017; }
.stat-value.high { color: var(--accent); }
.stat-value.critical { color: #8B0000; }

.stat-label {
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 24px;
  margin-bottom: 32px;
}

.chart-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 24px;
}

.chart-card h3 {
  font-size: 1.1rem;
  font-weight: 600;
  color: var(--wood);
  margin-bottom: 16px;
}

.chart-placeholder {
  height: 200px;
  display: flex;
  align-items: flex-end;
}

.chart-bars {
  display: flex;
  align-items: flex-end;
  gap: 4px;
  width: 100%;
  height: 100%;
}

.chart-bar {
  flex: 1;
  background: var(--wood-light);
  border-radius: 2px 2px 0 0;
  min-height: 4px;
  position: relative;
  transition: all 0.3s;
}

.chart-bar:hover {
  opacity: 0.8;
}

.threat-bar {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: var(--accent);
  border-radius: 2px 2px 0 0;
  opacity: 0.6;
}

.techniques-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.technique-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.tech-name {
  width: 100px;
  font-size: 0.85rem;
  font-weight: 500;
  flex-shrink: 0;
}

.tech-bar-container {
  flex: 1;
  height: 8px;
  background: var(--bg);
  border-radius: 4px;
  overflow: hidden;
}

.tech-bar {
  height: 100%;
  background: var(--wood);
  border-radius: 4px;
  transition: width 0.5s ease;
}

.tech-count {
  width: 40px;
  text-align: right;
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.alerts-section {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 24px;
}

.alerts-section h3 {
  font-size: 1.1rem;
  font-weight: 600;
  color: var(--wood);
  margin-bottom: 16px;
}

.alerts-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.alert-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px;
  border-radius: 6px;
  background: var(--bg);
  transition: all 0.2s;
}

.alert-item:hover {
  background: var(--wood-light);
}

.alert-severity {
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 0.75rem;
  font-weight: 600;
  width: 80px;
  text-align: center;
}

.alert-item.critical .alert-severity {
  background: rgba(139, 0, 0, 0.2);
  color: #8B0000;
}

.alert-item.high .alert-severity {
  background: rgba(199, 91, 91, 0.2);
  color: var(--accent);
}

.alert-item.medium .alert-severity {
  background: rgba(212, 160, 23, 0.2);
  color: #D4A017;
}

.alert-item.low .alert-severity {
  background: rgba(91, 140, 90, 0.2);
  color: var(--success);
}

.alert-content {
  flex: 1;
}

.alert-technique {
  font-weight: 600;
  font-size: 0.9rem;
}

.alert-details {
  font-size: 0.8rem;
  color: var(--text-secondary);
}

.alert-time {
  font-size: 0.8rem;
  color: var(--text-secondary);
  white-space: nowrap;
}

@media (max-width: 1200px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>