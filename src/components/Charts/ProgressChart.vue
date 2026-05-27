<template>
  <div class="progress-chart">
    <div class="chart-header">
      <h3 class="chart-title">{{ title }}</h3>
    </div>
    <div class="progress-list">
      <div
        v-for="item in data"
        :key="item.subjectId"
        class="progress-item"
      >
        <div class="progress-header">
          <span class="subject-name">{{ item.subjectName }}</span>
          <span class="progress-text">{{ item.viewedNotes }}/{{ item.totalNotes }}</span>
        </div>
        <div class="progress-bar-container">
          <div
            class="progress-bar"
            :style="{ width: item.progress + '%' }"
          ></div>
        </div>
        <div class="progress-percentage">{{ item.progress }}%</div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: ''
  },
  data: {
    type: Array,
    default: () => []
  }
})
</script>

<style scoped>
.progress-chart {
  background-color: #fff;
  padding: 24px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.chart-header {
  margin-bottom: 20px;
}

.chart-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.progress-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.progress-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.subject-name {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.progress-text {
  font-size: 13px;
  color: #666;
}

.progress-bar-container {
  height: 8px;
  background-color: #f0f0f0;
  border-radius: 4px;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background: linear-gradient(90deg, #1976d2 0%, #64b5f6 100%);
  border-radius: 4px;
  transition: width 0.3s ease;
}

.progress-percentage {
  font-size: 12px;
  color: #999;
  text-align: right;
}
</style>
