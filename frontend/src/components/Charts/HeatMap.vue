<template>
  <div class="heatmap-container">
    <div class="heatmap-header">
      <h3 class="heatmap-title">{{ title }}</h3>
      <div class="heatmap-legend">
        <span class="legend-label">Less</span>
        <div class="legend-colors">
          <span class="legend-color level-0"></span>
          <span class="legend-color level-1"></span>
          <span class="legend-color level-2"></span>
          <span class="legend-color level-3"></span>
          <span class="legend-color level-4"></span>
        </div>
        <span class="legend-label">More</span>
      </div>
    </div>
    
    <div class="heatmap-wrapper">
      <div class="heatmap-months">
        <div
          v-for="(month, idx) in months"
          :key="idx"
          class="month-label"
        >
          {{ month }}
        </div>
      </div>
      
      <div class="heatmap-grid">
        <div class="weekday-labels">
          <span class="weekday-label">M</span>
          <span class="weekday-label"></span>
          <span class="weekday-label">W</span>
          <span class="weekday-label"></span>
          <span class="weekday-label">F</span>
          <span class="weekday-label"></span>
          <span class="weekday-label">S</span>
        </div>
        
        <div class="heatmap-weeks">
          <div 
            v-for="(week, weekIndex) in weeks" 
            :key="weekIndex" 
            class="heatmap-week"
          >
            <div 
              v-for="(day, dayIndex) in week" 
              :key="dayIndex" 
              class="heatmap-cell"
              :class="getHeatLevel(day?.totalCount || 0)"
              :title="day ? `${day.date}: Studied${day.learningCount}times, Reviewed${day.reviewCount}times` : ''"
              @click="handleCellClick(day)"
            ></div>
          </div>
        </div>
      </div>
    </div>
    
    <div class="heatmap-summary">
      <div class="summary-item">
        <span class="summary-value">{{ totalActivity }}</span>
        <span class="summary-label">Study Days</span>
      </div>
      <div class="summary-item">
        <span class="summary-value">{{ totalLearning }}</span>
        <span class="summary-label">Study Count</span>
      </div>
      <div class="summary-item">
        <span class="summary-value">{{ totalReview }}</span>
        <span class="summary-label">Review Count</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: {
    type: String,
    default: 'Learning Heatmap'
  },
  data: {
    type: Array,
    default: () => []
  },
  days: {
    type: Number,
    default: 90
  }
})

const emit = defineEmits(['cell-click'])

const toDateKey = (d) => {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

// Build a complete N-day grid (today on the right), filling missing days with zeros.
const filledData = computed(() => {
  const byDate = new Map()
  props.data.forEach((d) => {
    if (d && d.date) {
      byDate.set(String(d.date).slice(0, 10), {
        learningCount: d.learningCount || 0,
        reviewCount: d.reviewCount || 0,
        totalCount: d.totalCount || ((d.learningCount || 0) + (d.reviewCount || 0))
      })
    }
  })

  const result = []
  const today = new Date()
  today.setHours(0, 0, 0, 0)

  // start = today - (days - 1)
  const start = new Date(today)
  start.setDate(start.getDate() - (props.days - 1))

  // To align by week columns, pad to the previous Sunday.
  const padBefore = start.getDay() // 0=Sun..6=Sat
  const gridStart = new Date(start)
  gridStart.setDate(gridStart.getDate() - padBefore)

  const totalCells = padBefore + props.days
  // round up to full weeks
  const totalWeeks = Math.ceil(totalCells / 7)
  const totalGrid = totalWeeks * 7

  for (let i = 0; i < totalGrid; i++) {
    const d = new Date(gridStart)
    d.setDate(gridStart.getDate() + i)
    const inRange = d >= start && d <= today
    if (!inRange) {
      result.push(null)
      continue
    }
    const key = toDateKey(d)
    const rec = byDate.get(key) || { learningCount: 0, reviewCount: 0, totalCount: 0 }
    result.push({
      date: key,
      weekday: d.getDay() + 1, // 1=Sun..7=Sat (matches old usage)
      learningCount: rec.learningCount,
      reviewCount: rec.reviewCount,
      totalCount: rec.totalCount,
      _dateObj: d
    })
  }
  return result
})

const weeks = computed(() => {
  const result = []
  const arr = filledData.value
  for (let i = 0; i < arr.length; i += 7) {
    result.push(arr.slice(i, i + 7))
  }
  return result
})

const months = computed(() => {
  // One label per week-column: show month name when this column's first real day
  // is in a different month than the previous column's.
  const labels = []
  let lastMonth = -1
  weeks.value.forEach((week) => {
    const firstReal = week.find((d) => d)
    if (!firstReal) {
      labels.push('')
      return
    }
    const m = firstReal._dateObj.getMonth()
    if (m !== lastMonth) {
      labels.push(firstReal._dateObj.toLocaleString('en-US', { month: 'short' }))
      lastMonth = m
    } else {
      labels.push('')
    }
  })
  return labels
})

const totalActivity = computed(() => {
  return filledData.value.filter((day) => day && day.totalCount > 0).length
})

const totalLearning = computed(() => {
  return filledData.value.reduce((sum, day) => sum + (day?.learningCount || 0), 0)
})

const totalReview = computed(() => {
  return filledData.value.reduce((sum, day) => sum + (day?.reviewCount || 0), 0)
})

const getHeatLevel = (count) => {
  if (!count) return 'level-0'
  if (count <= 2) return 'level-1'
  if (count <= 5) return 'level-2'
  if (count <= 10) return 'level-3'
  return 'level-4'
}

const handleCellClick = (day) => {
  if (day) {
    emit('cell-click', day)
  }
}
</script>

<style scoped>
.heatmap-container {
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  padding: 24px;
}

.heatmap-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.heatmap-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.heatmap-legend {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend-label {
  font-size: 12px;
  color: #999;
}

.legend-colors {
  display: flex;
  gap: 3px;
}

.legend-color {
  width: 14px;
  height: 14px;
  border-radius: 3px;
}

.level-0 { background-color: #ebedf0; }
.level-1 { background-color: #9be9a8; }
.level-2 { background-color: #40c463; }
.level-3 { background-color: #30a14e; }
.level-4 { background-color: #216e39; }

.heatmap-wrapper {
  overflow-x: auto;
}

.heatmap-months {
  display: flex;
  gap: 3px;
  margin-left: 24px;
  margin-bottom: 4px;
  width: max-content;
}

.month-label {
  font-size: 11px;
  color: #999;
  width: 12px;
  flex-shrink: 0;
  text-align: left;
  white-space: nowrap;
}

.heatmap-grid {
  display: flex;
  width: max-content;
}

.weekday-labels {
  display: flex;
  flex-direction: column;
  gap: 3px;
  margin-right: 4px;
  padding-top: 2px;
}

.weekday-label {
  height: 12px;
  font-size: 10px;
  color: #999;
  line-height: 12px;
}

.heatmap-weeks {
  display: flex;
  gap: 3px;
}

.heatmap-week {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.heatmap-cell {
  width: 12px;
  height: 12px;
  border-radius: 3px;
  cursor: pointer;
  transition: transform 0.15s ease;
}

.heatmap-cell:hover {
  transform: scale(1.3);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

.heatmap-cell.level-0 { background-color: #ebedf0; }
.heatmap-cell.level-1 { background-color: #9be9a8; }
.heatmap-cell.level-2 { background-color: #40c463; }
.heatmap-cell.level-3 { background-color: #30a14e; }
.heatmap-cell.level-4 { background-color: #216e39; }

.heatmap-summary {
  display: flex;
  justify-content: center;
  gap: 48px;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #eee;
}

.summary-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.summary-value {
  font-size: 24px;
  font-weight: 700;
  color: #1976d2;
}

.summary-label {
  font-size: 12px;
  color: #666;
}
</style>