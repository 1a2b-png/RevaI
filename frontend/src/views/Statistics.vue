<template>
  <div class="statistics-page">
    <div class="page-header">
      <h2 class="page-title">Learning Statistics</h2>
      <p class="page-subtitle">Track your learning progress and achievements</p>
    </div>

    <div class="stats-overview">
      <div class="overview-card">
        <div class="overview-icon">📖</div>
        <div class="overview-content">
          <div class="overview-value">{{ totalNotes }}</div>
          <div class="overview-label">Total Notes</div>
        </div>
      </div>
      <div class="overview-card">
        <div class="overview-icon">👁️</div>
        <div class="overview-content">
          <div class="overview-value">{{ viewedNotes }}</div>
          <div class="overview-label">Viewed Notes</div>
        </div>
      </div>
      <div class="overview-card">
        <div class="overview-icon">📝</div>
        <div class="overview-content">
          <div class="overview-value">{{ reviewCount }}</div>
          <div class="overview-label">Review Times</div>
        </div>
      </div>
      <div class="overview-card">
        <div class="overview-icon">📊</div>
        <div class="overview-content">
          <div class="overview-value">{{ avgProgress }}%</div>
          <div class="overview-label">Avg Progress</div>
        </div>
      </div>
    </div>

    <div class="chart-container">
      <BarChart title="Last 7 Days Learning/Review" :data="weeklyStats" />
    </div>

    <div class="timeframe-section">
      <TimeframeStats v-if="currentUserId" ref="timeframeStatsRef" :userId="currentUserId" />
    </div>

    <div class="radar-container">
      <KnowledgeRadar v-if="currentUserId" ref="radarRef" :userId="currentUserId" />
    </div>

    <div class="heatmap-container">
      <HeatMap title="Learning Activity (Last 90 Days)" :data="heatmapData" />
    </div>

    <div class="calendar-section">
      <ReviewCalendar v-if="currentUserId" :userId="currentUserId" />
    </div>

    <div class="achievements-section">
      <Achievements v-if="currentUserId" :userId="currentUserId" />
    </div>

    <div class="detailed-stats">
      <h3 class="section-title">Learning Details</h3>
      <div class="stats-table">
        <table>
          <thead>
            <tr>
              <th>Subject</th>
              <th>Total Notes</th>
              <th>Viewed</th>
              <th>Progress</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in subjectProgress" :key="item.subjectId">
              <td>{{ item.subjectName }}</td>
              <td>{{ item.totalNotes }}</td>
              <td>{{ item.viewedNotes }}</td>
              <td>
                <div class="mini-progress">
                  <div class="mini-bar" :style="{ width: item.progress + '%' }"></div>
                </div>
                <span class="progress-text">{{ item.progress }}%</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import BarChart from '../components/Charts/BarChart.vue'
import HeatMap from '../components/Charts/HeatMap.vue'
import Achievements from '../components/Achievements.vue'
import TimeframeStats from '../components/TimeframeStats.vue'
import KnowledgeRadar from '../components/KnowledgeRadar.vue'
import ReviewCalendar from '../components/ReviewCalendar.vue'
import { learningApi } from '../utils/learningApi'

const totalNotes = ref(0)
const viewedNotes = ref(0)
const reviewCount = ref(0)
const avgProgress = ref(0)
const weeklyStats = ref([])
const subjectProgress = ref([])
const heatmapData = ref([])
const currentUserId = ref(1)
const timeframeStatsRef = ref(null)
const radarRef = ref(null)

const formatWeeklyStats = (stats) => {
  return stats.map(stat => {
    const date = new Date(stat.statDate)
    return {
      date: date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' }),
      fullDate: stat.statDate,
      learningCount: stat.learningCount || 0,
      reviewCount: stat.reviewCount || 0
    }
  })
}

const loadStatistics = async () => {
  try {
    const stats = await learningApi.getStatistics(currentUserId.value)
    totalNotes.value = stats.totalNotes || 0
    viewedNotes.value = stats.viewedNotes || 0
    reviewCount.value = stats.reviewCount || 0
    avgProgress.value = stats.avgProgress || 0
    weeklyStats.value = formatWeeklyStats(stats.weeklyStats || [])
    subjectProgress.value = stats.subjectProgress || []
  } catch (error) {
    console.error('Failed to load statistics:', error)
    totalNotes.value = 0
    viewedNotes.value = 0
    reviewCount.value = 0
    avgProgress.value = 0
    weeklyStats.value = []
    subjectProgress.value = []
  }
}

const loadHeatmapData = async () => {
  try {
    const data = await learningApi.getLearningHeatmap(currentUserId.value, 90)
    // learningApi already returns the inner data field; tolerate both shapes.
    const list = Array.isArray(data) ? data : (data?.data || data?.list || [])
    heatmapData.value = list
  } catch (error) {
    console.error('Failed to load heatmap data:', error)
    heatmapData.value = []
  }
}

onMounted(async () => {
  const savedUser = localStorage.getItem('auth_user')
  if (savedUser) {
    try {
      const user = JSON.parse(savedUser)
      if (user.id) {
        currentUserId.value = user.id
      }
    } catch (e) {
      console.warn('Failed to parse user info', e)
    }
  }
  loadStatistics()
  loadHeatmapData()
  await nextTick()
  if (timeframeStatsRef.value) {
    timeframeStatsRef.value.loadStats()
  }
})
</script>

<style scoped>
.statistics-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
  max-width: 1200px;
  margin: 0 auto;
  width: 100%;
}

.page-header {
  margin-bottom: 8px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.page-subtitle {
  font-size: 14px;
  color: #666;
  margin: 8px 0 0;
}

.stats-overview {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.overview-card {
  background-color: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  display: flex;
  align-items: center;
  gap: 12px;
}

.overview-icon {
  font-size: 28px;
}

.overview-content {
  display: flex;
  flex-direction: column;
}

.overview-value {
  font-size: 22px;
  font-weight: 600;
  color: #1976d2;
}

.overview-label {
  font-size: 12px;
  color: #666;
}

.chart-container {
  width: 100%;
}

.timeframe-section {
  width: 100%;
}

.radar-container {
  width: 100%;
}

.heatmap-container {
  width: 100%;
}

.calendar-section {
  width: 100%;
}

.achievements-section {
  width: 100%;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0 0 16px;
}

.detailed-stats {
  background-color: #fff;
  padding: 24px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.stats-table {
  overflow-x: auto;
}

.stats-table table {
  width: 100%;
  border-collapse: collapse;
}

.stats-table th,
.stats-table td {
  padding: 12px;
  text-align: left;
  border-bottom: 1px solid #eee;
}

.stats-table th {
  font-weight: 600;
  color: #333;
  font-size: 13px;
  background-color: #fafafa;
}

.stats-table td {
  font-size: 14px;
  color: #666;
}

.stats-table tr:hover td {
  background-color: #fafafa;
}

.mini-progress {
  height: 8px;
  background-color: #f0f0f0;
  border-radius: 4px;
  overflow: hidden;
  width: 80px;
  display: inline-block;
  vertical-align: middle;
  margin-right: 8px;
}

.mini-bar {
  height: 100%;
  background: linear-gradient(90deg, #1976d2 0%, #64b5f6 100%);
  border-radius: 4px;
  transition: width 0.3s ease;
}

.progress-text {
  font-size: 13px;
  color: #666;
}

@media (max-width: 768px) {
  .stats-overview {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>