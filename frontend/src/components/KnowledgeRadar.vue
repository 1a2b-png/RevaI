<template>
  <div class="knowledge-radar">
    <div class="radar-header">
      <h3 class="radar-title">📊 Knowledge Mastery Radar</h3>
      <span class="subject-count">{{ subjectCount }} Subjects</span>
    </div>

    <div class="radar-container">
      <canvas
        v-show="radarData.length > 0"
        class="radar-chart"
        ref="chartRef"
        width="350"
        height="300"
      ></canvas>
      <div v-if="radarData.length === 0" class="radar-empty">
        <span class="empty-icon">📊</span>
        <p>No subject data yet. Complete some reviews to see your mastery radar.</p>
      </div>
    </div>

    <div class="subject-list">
      <div
        v-for="subject in radarData"
        :key="subject.subjectId"
        class="subject-item"
        :class="{ weak: subject.masteryScore < 50 }"
      >
        <div class="subject-info">
          <span class="subject-name">{{ subject.subjectName }}</span>
          <span class="mastery-badge" :style="{ backgroundColor: getMasteryColor(subject.masteryScore) }">
            {{ Math.round(subject.masteryScore) }}%
          </span>
        </div>
        <div class="subject-meta">
          <span class="meta-item">Reviews: {{ subject.reviewCount }}</span>
          <span class="meta-item">Difficulty: {{ subject.avgEaseFactor ? subject.avgEaseFactor.toFixed(2) : 'N/A' }}</span>
        </div>
        <div class="mastery-bar">
          <div
            class="mastery-fill"
            :style="{ width: subject.masteryScore + '%', backgroundColor: getMasteryColor(subject.masteryScore) }"
          ></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, onUnmounted, nextTick } from 'vue'
import { learningApi } from '../utils/learningApi'

const props = defineProps({
  userId: {
    type: Number,
    required: true
  }
})

const radarData = ref([])
const subjectCount = ref(0)
const chartRef = ref(null)
let chartInstance = null

const getMasteryColor = (score) => {
  if (score >= 80) return '#52c41a'
  if (score >= 60) return '#faad14'
  if (score >= 40) return '#ff7875'
  return '#ff4d4f'
}

const initChart = () => {
  if (!chartRef.value) return
  
  const labels = radarData.value.map(item => item.subjectName)
  const values = radarData.value.map(item => Math.round(item.masteryScore))
  
  const canvas = chartRef.value
  const ctx = canvas.getContext('2d')
  const centerX = canvas.width / 2
  const centerY = canvas.height / 2
  const radius = Math.min(centerX, centerY) - 20
  
  ctx.clearRect(0, 0, canvas.width, canvas.height)
  
  const levels = 5
  const angleStep = (Math.PI * 2) / labels.length
  
  for (let level = levels; level > 0; level--) {
    const levelRadius = (radius / levels) * level
    ctx.beginPath()
    for (let i = 0; i < labels.length; i++) {
      const angle = angleStep * i - Math.PI / 2
      const x = centerX + levelRadius * Math.cos(angle)
      const y = centerY + levelRadius * Math.sin(angle)
      if (i === 0) ctx.moveTo(x, y)
      else ctx.lineTo(x, y)
    }
    ctx.closePath()
    ctx.strokeStyle = '#e0e0e0'
    ctx.lineWidth = 1
    ctx.stroke()
    ctx.fillStyle = level % 2 === 0 ? '#fafafa' : '#ffffff'
    ctx.fill()
  }
  
  for (let i = 0; i < labels.length; i++) {
    const angle = angleStep * i - Math.PI / 2
    const x = centerX + radius * Math.cos(angle)
    const y = centerY + radius * Math.sin(angle)
    
    ctx.beginPath()
    ctx.moveTo(centerX, centerY)
    ctx.lineTo(x, y)
    ctx.strokeStyle = '#e0e0e0'
    ctx.lineWidth = 1
    ctx.stroke()
    
    ctx.fillStyle = '#333'
    ctx.font = '12px sans-serif'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    
    let labelX = x
    let labelY = y
    if (angle >= -Math.PI / 2 && angle < Math.PI / 2) {
      labelX += 8
    } else {
      labelX -= 8
    }
    ctx.fillText(labels[i], labelX, labelY)
  }
  
  ctx.beginPath()
  for (let i = 0; i < values.length; i++) {
    const angle = angleStep * i - Math.PI / 2
    const value = values[i] / 100
    const x = centerX + radius * value * Math.cos(angle)
    const y = centerY + radius * value * Math.sin(angle)
    if (i === 0) ctx.moveTo(x, y)
    else ctx.lineTo(x, y)
  }
  ctx.closePath()
  
  const gradient = ctx.createRadialGradient(centerX, centerY, 0, centerX, centerY, radius)
  gradient.addColorStop(0, 'rgba(74, 144, 217, 0.4)')
  gradient.addColorStop(1, 'rgba(74, 144, 217, 0.1)')
  ctx.fillStyle = gradient
  ctx.fill()
  
  ctx.strokeStyle = '#4a90d9'
  ctx.lineWidth = 2
  ctx.stroke()
  
  for (let i = 0; i < values.length; i++) {
    const angle = angleStep * i - Math.PI / 2
    const value = values[i] / 100
    const x = centerX + radius * value * Math.cos(angle)
    const y = centerY + radius * value * Math.sin(angle)
    
    ctx.beginPath()
    ctx.arc(x, y, 4, 0, Math.PI * 2)
    ctx.fillStyle = '#4a90d9'
    ctx.fill()
    ctx.strokeStyle = '#fff'
    ctx.lineWidth = 2
    ctx.stroke()
  }
}

const loadRadarData = async () => {
  try {
    const data = await learningApi.getKnowledgeRadarData(props.userId)
    // learningApi already unwraps `data.data`; what we get here is the inner payload.
    // Tolerate both shapes (defensive against backend changes).
    const list = Array.isArray(data) ? data : (data?.data || data?.list || [])
    radarData.value = list
    subjectCount.value = (Array.isArray(data) ? list.length : (data?.subjectCount || list.length)) || 0

    // Wait for v-show / v-if to update the DOM before drawing
    await nextTick()
    if (chartRef.value && radarData.value.length > 0) {
      initChart()
    }
  } catch (error) {
    console.error('Failed to load knowledge radar data:', error)
    radarData.value = []
    subjectCount.value = 0
  }
}

watch(() => props.userId, () => {
  loadRadarData()
})

onMounted(() => {
  loadRadarData()
})

onUnmounted(() => {
  if (chartInstance) {
    chartInstance.dispose()
  }
})

defineExpose({
  loadRadarData
})
</script>

<style scoped>
.knowledge-radar {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.radar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.radar-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.subject-count {
  font-size: 13px;
  color: #999;
}

.radar-container {
  display: flex;
  justify-content: center;
  margin-bottom: 20px;
}

.radar-empty {
  text-align: center;
  padding: 40px 20px;
  color: #999;
}

.radar-empty .empty-icon {
  font-size: 36px;
  display: block;
  margin-bottom: 8px;
}

.radar-empty p {
  margin: 0;
  font-size: 13px;
}

.radar-chart {
  max-width: 100%;
}

.subject-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.subject-item {
  padding: 12px 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border-left: 3px solid #4a90d9;
  transition: all 0.2s;
}

.subject-item.weak {
  border-left-color: #ff4d4f;
  background: #fff5f5;
}

.subject-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.subject-name {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.mastery-badge {
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  color: white;
}

.subject-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 8px;
}

.meta-item {
  font-size: 12px;
  color: #666;
}

.mastery-bar {
  height: 6px;
  background: #e9ecef;
  border-radius: 3px;
  overflow: hidden;
}

.mastery-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.3s ease;
}
</style>