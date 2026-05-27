<template>
  <div class="timeframe-stats">
    <div class="stats-header">
      <h3 class="stats-title">Multi-Timeframe Statistics</h3>
      <div class="time-selector">
        <button
          v-for="period in periods"
          :key="period.value"
          class="period-btn"
          :class="{ active: selectedPeriod === period.value }"
          @click="selectedPeriod = period.value"
        >
          {{ period.label }}
        </button>
      </div>
    </div>

    <div class="stats-cards">
      <div class="stat-card" v-for="(item, key) in currentStats" :key="key">
        <div class="card-header">
          <span class="card-label">{{ getLabel(key) }}</span>
          <span class="card-period">{{ getPeriodLabel(key) }}</span>
        </div>
        <div class="card-values">
          <div class="main-value">
            <span class="value">{{ getMainValue(item) }}</span>
            <span class="unit">times</span>
          </div>
          <div class="secondary-values">
            <span class="secondary-item">
              <span class="secondary-label">Learning:</span>
              <span class="secondary-value">{{ getLearningCount(item) }}</span>
            </span>
            <span class="secondary-item">
              <span class="secondary-label">Review:</span>
              <span class="secondary-value">{{ getReviewCount(item) }}</span>
            </span>
          </div>
        </div>
        <div class="change-indicator" v-if="getChange(item) !== null">
          <span class="change-value" :class="getChangeClass(item)">
            {{ getChangeIcon(item) }} {{ Math.abs(getChange(item)).toFixed(1) }}%
          </span>
          <span class="change-label">vs Previous</span>
        </div>
      </div>
    </div>

    <div class="comparison-chart">
      <h4 class="chart-title">Data Comparison</h4>
      <div class="bar-comparison">
        <div class="comparison-row" v-for="(item, key) in currentStats" :key="key">
          <span class="comparison-label">{{ getLabel(key) }}</span>
          <div class="bar-container">
            <div class="bar current-bar" :style="{ width: getBarWidth(item) + '%' }"></div>
          </div>
          <span class="bar-value">{{ getMainValue(item) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { learningApi } from '../utils/learningApi'

const props = defineProps({
  userId: {
    type: Number,
    required: true
  }
})

const statsData = ref(null)
const selectedPeriod = ref('week')
const periods = [
  { label: 'This Week', value: 'week' },
  { label: 'This Month', value: 'month' },
  { label: 'This Quarter', value: 'quarter' }
]

const currentStats = computed(() => {
  if (!statsData.value) return {}
  const periodData = statsData.value[selectedPeriod.value]
  if (!periodData) return {}

  const current = periodData.current || {}
  return {
    current: current,
    previous: periodData.previous || {},
    change: periodData.change || 0,
    changePercent: periodData.changePercent || 0
  }
})

const getLabel = (key) => {
  const labels = {
    current: 'Current',
    previous: 'Previous',
    change: 'Change',
    changePercent: 'Change Rate'
  }
  return labels[key] || key
}

const getPeriodLabel = (key) => {
  const labels = {
    current: selectedPeriod.value === 'week' ? 'This Week' : selectedPeriod.value === 'month' ? 'This Month' : 'This Quarter',
    previous: selectedPeriod.value === 'week' ? 'Last Week' : selectedPeriod.value === 'month' ? 'Last Month' : 'Last Quarter'
  }
  return labels[key] || ''
}

const getMainValue = (item) => {
  if (!item) return 0
  if (typeof item.learningCount === 'number') {
    return item.learningCount
  }
  if (item.stats) {
    return item.stats.learningCount || 0
  }
  return 0
}

const getLearningCount = (item) => {
  if (!item) return 0
  if (typeof item.learningCount === 'number') {
    return item.learningCount
  }
  if (item.stats) {
    return item.stats.learningCount || 0
  }
  return 0
}

const getReviewCount = (item) => {
  if (!item) return 0
  if (typeof item.reviewCount === 'number') {
    return item.reviewCount
  }
  if (item.stats) {
    return item.stats.reviewCount || 0
  }
  return 0
}

const getChange = (item) => {
  if (!item || typeof item !== 'object') return null
  if (item.changePercent !== undefined) {
    return item.changePercent
  }
  return null
}

const getChangeClass = (item) => {
  const change = getChange(item)
  if (change === null) return ''
  return change >= 0 ? 'positive' : 'negative'
}

const getChangeIcon = (item) => {
  const change = getChange(item)
  if (change === null) return ''
  return change >= 0 ? '↑' : '↓'
}

const getBarWidth = (item) => {
  const value = getMainValue(item)
  if (!statsData.value) return 0
  const maxValue = getMaxValue()
  if (maxValue === 0) return 0
  return Math.min((value / maxValue) * 100, 100)
}

const getMaxValue = () => {
  if (!statsData.value) return 0
  let max = 0
  for (const period of ['week', 'month', 'quarter']) {
    const periodData = statsData.value[period]
    if (periodData && periodData.current) {
      const value = periodData.current.learningCount || 0
      if (value > max) max = value
    }
  }
  return max
}

const loadStats = async () => {
  try {
    const data = await learningApi.getMultiTimeframeStats(props.userId, 30)
    statsData.value = {
      week: data.week || {},
      month: data.month || {},
      quarter: data.quarter || {}
    }
  } catch (error) {
    console.error('Failed to load multi-timeframe stats:', error)
    statsData.value = {
      week: { current: { learningCount: 0, reviewCount: 0 }, previous: { learningCount: 0, reviewCount: 0 }, change: 0, changePercent: 0 },
      month: { current: { learningCount: 0, reviewCount: 0 }, previous: { learningCount: 0, reviewCount: 0 }, change: 0, changePercent: 0 },
      quarter: { current: { learningCount: 0, reviewCount: 0 }, previous: { learningCount: 0, reviewCount: 0 }, change: 0, changePercent: 0 }
    }
  }
}

defineExpose({
  loadStats
})
</script>

<style scoped>
.timeframe-stats {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.stats-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.stats-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.time-selector {
  display: flex;
  gap: 8px;
}

.period-btn {
  padding: 6px 14px;
  border: 1px solid #e0e0e0;
  background: white;
  border-radius: 6px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.period-btn:hover {
  border-color: #4a90d9;
  color: #4a90d9;
}

.period-btn.active {
  background: #4a90d9;
  border-color: #4a90d9;
  color: white;
}

.stats-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 10px;
  border: 1px solid #e9ecef;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.card-label {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.card-period {
  font-size: 12px;
  color: #999;
}

.card-values {
  margin-bottom: 10px;
}

.main-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-bottom: 8px;
}

.main-value .value {
  font-size: 28px;
  font-weight: 700;
  color: #4a90d9;
}

.main-value .unit {
  font-size: 14px;
  color: #999;
}

.secondary-values {
  display: flex;
  gap: 16px;
}

.secondary-item {
  font-size: 12px;
}

.secondary-label {
  color: #999;
}

.secondary-value {
  color: #666;
  font-weight: 500;
}

.change-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}

.change-value {
  font-weight: 600;
}

.change-value.positive {
  color: #52c41a;
}

.change-value.negative {
  color: #ff4d4f;
}

.change-label {
  color: #999;
}

.comparison-chart {
  background: #f8f9fa;
  padding: 16px;
  border-radius: 10px;
}

.chart-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin: 0 0 16px 0;
}

.bar-comparison {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.comparison-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.comparison-label {
  width: 50px;
  font-size: 13px;
  color: #666;
}

.bar-container {
  flex: 1;
  height: 20px;
  background: #e9ecef;
  border-radius: 4px;
  overflow: hidden;
}

.bar {
  height: 100%;
  border-radius: 4px;
  transition: width 0.3s ease;
}

.current-bar {
  background: linear-gradient(90deg, #4a90d9, #67b26f);
}

.bar-value {
  width: 40px;
  font-size: 13px;
  font-weight: 600;
  color: #333;
  text-align: right;
}

@media (max-width: 768px) {
  .stats-cards {
    grid-template-columns: 1fr;
  }
}
</style>