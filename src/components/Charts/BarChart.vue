<template>
  <div class="bar-chart">
    <div class="chart-header">
      <h3 class="chart-title">{{ title }}</h3>
    </div>
    <div class="chart-container">
      <div class="chart-bars">
        <div
          v-for="(item, index) in data"
          :key="index"
          class="bar-group"
        >
          <div class="bar-wrapper">
            <div
              class="bar learning-bar"
              :style="{ height: getBarHeight(item.learningCount) + '%' }"
            >
              <span class="bar-value">{{ item.learningCount }}</span>
            </div>
            <div
              class="bar review-bar"
              :style="{ height: getBarHeight(item.reviewCount) + '%' }"
            >
              <span class="bar-value">{{ item.reviewCount }}</span>
            </div>
          </div>
          <div class="bar-label">{{ item.date }}</div>
        </div>
      </div>
    </div>
    <div class="chart-legend">
      <div class="legend-item">
        <span class="legend-color learning-color"></span>
        <span class="legend-text">Learning (notes)</span>
      </div>
      <div class="legend-item">
        <span class="legend-color review-color"></span>
        <span class="legend-text">Review (times)</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: {
    type: String,
    default: ''
  },
  data: {
    type: Array,
    default: () => []
  }
})

const maxValue = computed(() => {
  const allValues = props.data.flatMap(item => [item.learningCount, item.reviewCount])
  return Math.max(...allValues, 1)
})

const getBarHeight = (value) => {
  if (maxValue.value === 0) return 0
  return (value / maxValue.value) * 100
}
</script>

<style scoped>
.bar-chart {
  background-color: #fff;
  padding: 24px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.chart-header {
  margin-bottom: 24px;
}

.chart-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.chart-container {
  height: 200px;
  display: flex;
  align-items: flex-end;
}

.chart-bars {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  width: 100%;
  height: 100%;
  padding-top: 30px;
  position: relative;
}

.bar-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}

.bar-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 4px;
  height: 160px;
}

.bar {
  width: 24px;
  border-radius: 4px 4px 0 0;
  position: relative;
  transition: height 0.3s ease;
  min-height: 4px;
}

.bar-value {
  position: absolute;
  top: -24px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 11px;
  font-weight: 600;
  color: #666;
  white-space: nowrap;
}

.learning-bar {
  background: linear-gradient(180deg, #1976d2 0%, #42a5f5 100%);
}

.review-bar {
  background: linear-gradient(180deg, #66bb6a 0%, #81c784 100%);
}

.bar-label {
  margin-top: 8px;
  font-size: 11px;
  color: #999;
  text-align: center;
}

.chart-legend {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #eee;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.legend-color {
  width: 16px;
  height: 16px;
  border-radius: 3px;
}

.learning-color {
  background: linear-gradient(180deg, #1976d2 0%, #42a5f5 100%);
}

.review-color {
  background: linear-gradient(180deg, #66bb6a 0%, #81c784 100%);
}

.legend-text {
  font-size: 13px;
  color: #666;
}
</style>
