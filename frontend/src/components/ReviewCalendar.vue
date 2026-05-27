<template>
  <div class="review-calendar">
    <div class="calendar-header">
      <h3 class="calendar-title">📅 Review Calendar</h3>
      <div class="date-selector">
        <button class="nav-btn" @click="prevMonth">◀</button>
        <span class="current-month">{{ currentYear }}-{{ currentMonth + 1 }}</span>
        <button class="nav-btn" @click="nextMonth">▶</button>
      </div>
    </div>

    <div class="calendar-stats">
      <div class="stat-item">
        <span class="stat-value">{{ totalReviewCount }}</span>
        <span class="stat-label">Total Reviews</span>
      </div>
      <div class="stat-item">
        <span class="stat-value">{{ activeDays }}</span>
        <span class="stat-label">Active Days</span>
      </div>
      <div class="stat-item">
        <span class="stat-value">{{ avgPerDay }}</span>
        <span class="stat-label">Avg/Day</span>
      </div>
    </div>

    <div class="calendar-grid">
      <div class="calendar-weekdays">
        <div v-for="day in weekdays" :key="day" class="weekday">{{ day }}</div>
      </div>
      <div class="calendar-days">
        <div
          v-for="(day, index) in calendarDays"
          :key="index"
          class="calendar-day"
          :class="{
            'other-month': !day.isCurrentMonth,
            'today': day.isToday,
            'has-records': day.dayReviewCount > 0,
            'selected': day.date === selectedDate
          }"
          @click="selectDate(day)"
        >
          <span class="day-number">{{ day.day }}</span>
          <div v-if="day.dayReviewCount > 0" class="day-dot" :style="{ backgroundColor: getDotColor(day.dayReviewCount) }"></div>
        </div>
      </div>
    </div>

    <div v-if="selectedDateData" class="date-detail">
      <h4 class="detail-title">{{ selectedDate }} Review Records</h4>
      <div v-if="selectedDateData.records && selectedDateData.records.length > 0">
        <div
          v-for="record in selectedDateData.records"
          :key="record.id"
          class="record-item"
        >
          <div class="record-header">
            <span class="record-title">{{ record.noteTitle }}</span>
            <span class="record-type" :class="record.recordType">{{ getRecordTypeLabel(record.recordType) }}</span>
          </div>
          <div class="record-meta">
            <span class="meta-tag">{{ record.subjectName }}</span>
            <span class="meta-info">Reviews: {{ record.reviewCount }}</span>
          </div>
        </div>
      </div>
      <div v-else class="empty-state">
        <span class="empty-icon">📝</span>
        <p>No review records for this day</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { learningApi } from '../utils/learningApi'

const props = defineProps({
  userId: {
    type: Number,
    required: true
  }
})

const weekdays = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']
const currentYear = ref(new Date().getFullYear())
const currentMonth = ref(new Date().getMonth())
const selectedDate = ref(null)
const calendarData = ref([])
const totalReviewCount = ref(0)
const activeDays = ref(0)

const avgPerDay = computed(() => {
  if (activeDays.value === 0) return 0
  return (totalReviewCount.value / activeDays.value).toFixed(1)
})

const calendarDays = computed(() => {
  const days = []
  const firstDay = new Date(currentYear.value, currentMonth.value, 1)
  const lastDay = new Date(currentYear.value, currentMonth.value + 1, 0)
  const startDay = firstDay.getDay()
  
  const prevMonthLastDay = new Date(currentYear.value, currentMonth.value, 0).getDate()
  for (let i = startDay - 1; i >= 0; i--) {
    const day = prevMonthLastDay - i
    const date = new Date(currentYear.value, currentMonth.value - 1, day)
    days.push({
      day,
      date: date.toISOString().split('T')[0],
      isCurrentMonth: false,
      isToday: false,
      dayReviewCount: 0
    })
  }
  
  const today = new Date()
  for (let i = 1; i <= lastDay.getDate(); i++) {
    const date = new Date(currentYear.value, currentMonth.value, i)
    const dateStr = date.toISOString().split('T')[0]
    const calendarItem = calendarData.value.find(d => d.date === dateStr)
    
    days.push({
      day: i,
      date: dateStr,
      isCurrentMonth: true,
      isToday: dateStr === today.toISOString().split('T')[0],
      dayReviewCount: calendarItem ? calendarItem.dayReviewCount : 0,
      records: calendarItem ? calendarItem.records : []
    })
  }
  
  const remainingDays = 42 - days.length
  for (let i = 1; i <= remainingDays; i++) {
    const date = new Date(currentYear.value, currentMonth.value + 1, i)
    days.push({
      day: i,
      date: date.toISOString().split('T')[0],
      isCurrentMonth: false,
      isToday: false,
      dayReviewCount: 0
    })
  }
  
  return days
})

const selectedDateData = computed(() => {
  if (!selectedDate.value) return null
  return calendarData.value.find(d => d.date === selectedDate.value)
})

const getDotColor = (count) => {
  if (count >= 10) return '#52c41a'
  if (count >= 5) return '#faad14'
  if (count >= 1) return '#4a90d9'
  return '#e0e0e0'
}

const getRecordTypeLabel = (type) => {
  const types = {
    'note': 'Note',
    'exam_wrong': 'Wrong Question',
    'default': 'Other'
  }
  return types[type] || types.default
}

const prevMonth = () => {
  if (currentMonth.value === 0) {
    currentMonth.value = 11
    currentYear.value--
  } else {
    currentMonth.value--
  }
  loadCalendarData()
}

const nextMonth = () => {
  if (currentMonth.value === 11) {
    currentMonth.value = 0
    currentYear.value++
  } else {
    currentMonth.value++
  }
  loadCalendarData()
}

const selectDate = (day) => {
  selectedDate.value = day.date
}

const loadCalendarData = async () => {
  const startDate = new Date(currentYear.value, currentMonth.value, 1).toISOString().split('T')[0]
  const endDate = new Date(currentYear.value, currentMonth.value + 1, 0).toISOString().split('T')[0]
  
  try {
    const data = await learningApi.getReviewCalendar(props.userId, startDate, endDate)
    calendarData.value = data.data || []
    totalReviewCount.value = data.totalReviewCount || 0
    activeDays.value = data.activeDays || 0
  } catch (error) {
    console.error('Failed to load calendar data:', error)
    calendarData.value = []
    totalReviewCount.value = 0
    activeDays.value = 0
  }
}

watch([currentYear, currentMonth], () => {
  selectedDate.value = null
})

watch(() => props.userId, () => {
  loadCalendarData()
})

onMounted(() => {
  loadCalendarData()
})

defineExpose({
  loadCalendarData
})
</script>

<style scoped>
.review-calendar {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.calendar-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.date-selector {
  display: flex;
  align-items: center;
  gap: 12px;
}

.nav-btn {
  width: 32px;
  height: 32px;
  border: 1px solid #e0e0e0;
  background: white;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  color: #666;
  transition: all 0.2s;
}

.nav-btn:hover {
  background: #f5f5f5;
  border-color: #4a90d9;
}

.current-month {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.calendar-stats {
  display: flex;
  justify-content: space-around;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  margin-bottom: 16px;
}

.stat-item {
  text-align: center;
}

.stat-value {
  display: block;
  font-size: 24px;
  font-weight: 700;
  color: #4a90d9;
}

.stat-label {
  font-size: 12px;
  color: #999;
}

.calendar-grid {
  margin-bottom: 16px;
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
  margin-bottom: 8px;
}

.weekday {
  text-align: center;
  font-size: 12px;
  color: #999;
  padding: 8px 0;
}

.calendar-days {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
}

.calendar-day {
  position: relative;
  min-height: 60px;
  max-height: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 14px;
  color: #333;
}

.calendar-day:hover {
  background: #e3f2fd;
}

.calendar-day.other-month {
  color: #ccc;
}

.calendar-day.today {
  background: #4a90d9;
  color: white;
}

.calendar-day.has-records:not(.today) {
  background: #e3f2fd;
}

.calendar-day.selected {
  background: #1976d2;
  color: white;
}

.day-number {
  font-size: 14px;
}

.day-dot {
  position: absolute;
  bottom: 4px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.calendar-day.today .day-dot,
.calendar-day.selected .day-dot {
  background: white !important;
}

.date-detail {
  padding-top: 16px;
  border-top: 1px solid #e9ecef;
}

.detail-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin: 0 0 12px 0;
}

.record-item {
  padding: 12px;
  background: #f8f9fa;
  border-radius: 8px;
  margin-bottom: 8px;
}

.record-item:last-child {
  margin-bottom: 0;
}

.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.record-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.record-type {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.record-type.note {
  background: #e3f2fd;
  color: #1976d2;
}

.record-type.exam_wrong {
  background: #ffebee;
  color: #c62828;
}

.record-meta {
  display: flex;
  gap: 12px;
}

.meta-tag {
  padding: 2px 6px;
  background: #e0e0e0;
  border-radius: 4px;
  font-size: 12px;
  color: #666;
}

.meta-info {
  font-size: 12px;
  color: #999;
}

.empty-state {
  text-align: center;
  padding: 24px;
  background: #fafafa;
  border-radius: 8px;
}

.empty-icon {
  font-size: 32px;
  display: block;
  margin-bottom: 8px;
}

.empty-state p {
  margin: 0;
  color: #999;
  font-size: 14px;
}
</style>