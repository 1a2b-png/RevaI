<template>
  <div class="achievements-panel">
    <div class="achievements-header">
      <h3 class="achievements-title">🏆 Achievements</h3>
      <div class="achievements-stats">
        <span class="stat-item">
          <span class="stat-value">{{ stats.completedCount || 0 }}</span>
          <span class="stat-label">/ {{ stats.totalAchievements || 0 }}</span>
        </span>
        <span class="stat-item points">
          <span class="stat-value">{{ stats.totalPoints || 0 }}</span>
          <span class="stat-label"> Points</span>
        </span>
      </div>
    </div>

    <div class="streak-info" v-if="stats.currentStreak > 0">
      <span class="streak-badge">🔥 Learning Streak: {{ stats.currentStreak }} Days</span>
      <span class="streak-best">Best: {{ stats.longestStreak }} Days</span>
    </div>

    <div class="achievements-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        class="tab-btn"
        :class="{ active: activeTab === tab.value }"
        @click="activeTab = tab.value"
      >
        {{ tab.label }}
      </button>
    </div>

    <div class="achievements-grid">
      <div
        v-for="achievement in filteredAchievements"
        :key="achievement.id"
        class="achievement-card"
        :class="{ unlocked: achievement.unlocked, locked: !achievement.unlocked }"
      >
        <div class="achievement-icon">{{ achievement.icon }}</div>
        <div class="achievement-info">
          <h4 class="achievement-name">{{ achievement.name }}</h4>
          <p class="achievement-desc">{{ achievement.description }}</p>
          <div class="achievement-meta">
            <span class="achievement-points">+{{ achievement.points }} Points</span>
            <span v-if="achievement.unlocked" class="achievement-date">
              {{ formatDate(achievement.unlockedAt) }}
            </span>
          </div>
        </div>
        <div v-if="!achievement.unlocked" class="achievement-progress">
          <div class="progress-bar-small">
            <div
              class="progress-fill-small"
              :style="{ width: getProgressPercent(achievement) + '%' }"
            ></div>
          </div>
          <span class="progress-text-small">
            {{ achievement.progress || 0 }} / {{ achievement.requirementValue }}
          </span>
        </div>
      </div>
    </div>

    <div v-if="filteredAchievements.length === 0" class="empty-state">
      <p>No {{ activeTab === 'all' ? '' : activeTab }} achievements yet</p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'

const props = defineProps({
  userId: {
    type: Number,
    required: true
  }
})

const achievements = ref([])
const stats = ref({
  completedCount: 0,
  totalPoints: 0,
  currentStreak: 0,
  longestStreak: 0,
  totalAchievements: 0
})

const activeTab = ref('all')
const tabs = [
  { label: 'All', value: 'all' },
  { label: 'Learning', value: 'learning' },
  { label: 'Review', value: 'review' },
  { label: 'Streak', value: 'streak' },
  { label: 'Exam', value: 'exam' }
]

const filteredAchievements = computed(() => {
  if (activeTab.value === 'all') {
    return achievements.value
  }
  return achievements.value.filter(a => a.category === activeTab.value)
})

const loadAchievements = async () => {
  try {
    const res = await fetch(`/api/achievements?userId=${props.userId}`)
    const data = await res.json()
    if (data.success) {
      achievements.value = data.data || []
    }

    const statsRes = await fetch(`/api/achievements/stats?userId=${props.userId}`)
    const statsData = await statsRes.json()
    if (statsData.success) {
      stats.value = statsData.data || {}
    }
  } catch (error) {
    console.error('Failed to load achievements:', error)
  }
}

const getProgressPercent = (achievement) => {
  const progress = achievement.progress || 0
  const target = achievement.requirementValue || 1
  return Math.min((progress / target) * 100, 100)
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getMonth() + 1}/${date.getDate()}`
}

onMounted(() => {
  loadAchievements()
})
</script>

<style scoped>
.achievements-panel {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.achievements-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.achievements-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.achievements-stats {
  display: flex;
  gap: 16px;
}

.stat-item {
  font-size: 14px;
}

.stat-value {
  font-weight: 600;
  color: #4a90d9;
}

.stat-label {
  color: #999;
}

.points .stat-value {
  color: #f5a623;
}

.streak-info {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: linear-gradient(135deg, #ff6b6b, #ffa500);
  border-radius: 8px;
  margin-bottom: 16px;
  color: white;
}

.streak-badge {
  font-weight: 600;
  font-size: 14px;
}

.streak-best {
  font-size: 12px;
  opacity: 0.9;
}

.achievements-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  border-bottom: 1px solid #eee;
  padding-bottom: 12px;
}

.tab-btn {
  padding: 6px 12px;
  border: none;
  background: transparent;
  color: #666;
  font-size: 13px;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}

.tab-btn:hover {
  background: #f5f5f5;
}

.tab-btn.active {
  background: #4a90d9;
  color: white;
}

.achievements-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}

.achievement-card {
  display: grid;
  grid-template-columns: 48px 1fr;
  grid-template-rows: auto auto;
  column-gap: 12px;
  row-gap: 10px;
  align-items: start;
  padding: 14px;
  border-radius: 10px;
  border: 1px solid #eee;
  background: #fafafa;
  transition: all 0.2s;
}

.achievement-card.unlocked {
  background: linear-gradient(135deg, #fff9e6, #fff);
  border-color: #f5a623;
}

.achievement-card.locked {
  opacity: 0.6;
}

.achievement-icon {
  font-size: 32px;
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.achievement-info {
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.achievement-name {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin: 0 0 4px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.achievement-desc {
  font-size: 12px;
  color: #666;
  margin: 0 0 8px 0;
  line-height: 1.4;
}

.achievement-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.achievement-points {
  font-size: 11px;
  color: #f5a623;
  font-weight: 500;
}

.achievement-date {
  font-size: 11px;
  color: #999;
}

.achievement-progress {
  grid-column: 1 / -1;
  width: 100%;
  margin-top: 0;
}

.progress-bar-small {
  height: 4px;
  background: #e0e0e0;
  border-radius: 2px;
  overflow: hidden;
}

.progress-fill-small {
  height: 100%;
  background: linear-gradient(90deg, #4a90d9, #67b26f);
  border-radius: 2px;
  transition: width 0.3s;
}

.progress-text-small {
  display: block;
  font-size: 10px;
  color: #999;
  margin-top: 4px;
  text-align: right;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: #999;
}
</style>