<template>
  <div class="review-page">
    <div class="page-header">
      <h1 class="page-title">Review</h1>
      <p class="page-subtitle">Practice based on your learning progress using spaced repetition.</p>
    </div>

    <div class="review-stats">
      <!-- Main card: today's reviewed questions -->
      <div class="overview-card">
        <div class="overview-header">
          <span class="overview-icon">📊</span>
          <span class="overview-title">Questions Reviewed Today</span>
        </div>
        <div class="overview-stats">
          <div class="overview-item">
            <span class="overview-label">Reviewed</span>
            <span class="overview-value total">{{ completedToday }}</span>
          </div>
          <div class="overview-item">
            <span class="overview-label">Pending</span>
            <span class="overview-value pending">{{ noteReviewCount + examWrongReviewCount }}</span>
          </div>
        </div>
      </div>

      <!-- Category cards -->
      <div class="category-cards">
        <div class="stat-card">
          <span class="stat-label">📝 Note Review</span>
          <div class="review-detail">
            <span class="review-done">{{ noteCompletedToday }}</span>
            <span class="review-separator">/</span>
            <span class="review-total">{{ noteTotalCount }}</span>
          </div>
        </div>
        <div class="stat-card">
          <span class="stat-label">❌ Wrong Question Review</span>
          <div class="review-detail">
            <span class="review-done">{{ examWrongCompletedToday }}</span>
            <span class="review-separator">/</span>
            <span class="review-total">{{ examWrongTotalCount }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="tab-container">
      <div class="tab-buttons">
        <button
          class="tab-btn"
          :class="{ active: activeTab === 'notes' }"
          @click="activeTab = 'notes'"
        >
          📖 Notes ({{ noteReviewCount }})
        </button>
        <button
          class="tab-btn"
          :class="{ active: activeTab === 'exam-wrongs' }"
          @click="activeTab = 'exam-wrongs'"
        >
          ❌ Wrong Questions ({{ examWrongReviewCount }})
        </button>
      </div>

      <div v-if="loading" class="loading">Loading...</div>

      <div v-else-if="activeTab === 'notes'" class="tab-content">
        <div v-if="noteItems.length === 0" class="empty-state">
          <p>No notes to review. Great job!</p>
        </div>
        <div v-else class="review-cards">
          <div v-for="item in noteItems" :key="item.id" class="review-card note-card">
            <div class="card-header">
              <span class="subject-badge">{{ item.subjectName || 'General' }}</span>
              <span class="meta-item">Review #{{ item.reviewCount || 1 }}</span>
            </div>
            <div class="card-content">
              <h3 class="card-title">{{ item.noteTitle }}</h3>
              <p class="card-summary">{{ item.contentSummary || 'No content summary available' }}</p>
            </div>
            <div class="card-footer">
              <div class="review-info">
                <span class="info-item">Interval: {{ item.intervalDays || 1 }} days</span>
                <span class="info-item">Ease: {{ ((item.easeFactor || 2.5) * 100).toFixed(0) }}%</span>
              </div>
              <div class="rating-buttons">
                <button
                  v-for="level in ratingLevels"
                  :key="level.value"
                  class="rating-btn"
                  :class="level.class"
                  @click="handleNoteReview(item, level.value)"
                  :title="level.description"
                >
                  {{ level.label }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-if="activeTab === 'exam-wrongs'" class="tab-content">
        <div v-if="examWrongItems.length === 0" class="empty-state">
          <p>No wrong questions to review. Keep up the good work!</p>
        </div>
        <div v-else class="review-cards grouped">
          <div v-for="(items, subjectName) in examWrongItemsBySubject" :key="subjectName" class="subject-group">
            <div class="subject-header" @click="toggleSubject(subjectName)">
              <h2 class="subject-title">📚 {{ subjectName }}</h2>
              <div class="subject-header-right">
                <span class="subject-count">{{ items.length }} wrong questions</span>
                <span class="expand-icon">{{ isSubjectExpanded(subjectName) ? '▼' : '▶' }}</span>
              </div>
            </div>
            <div v-show="isSubjectExpanded(subjectName)" class="subject-cards">
              <div v-for="item in items" :key="item.id" class="review-card exam-wrong-card">
                <div class="card-header">
                  <span class="exam-badge">Exam Wrong Question</span>
                  <span class="meta-item">Review #{{ item.reviewCount || 1 }}</span>
                </div>
                <div class="card-content">
                  <h3 class="card-title">{{ item.noteTitle }}</h3>
                  <div class="question-box">
                    <p class="question-stem">{{ item.contentSummary }}</p>
                    <div class="answer-comparison">
                      <div class="answer-row wrong">
                        <span class="answer-label">Your Answer:</span>
                        <span class="answer-value">{{ item.userWrongAnswer || 'N/A' }}</span>
                      </div>
                      <div class="answer-row correct">
                        <span class="answer-label">Correct Answer:</span>
                        <span class="answer-value">{{ item.correctAnswer || 'N/A' }}</span>
                      </div>
                    </div>
                    <div v-if="item.explanation" class="explanation-box">
                      <span class="explanation-label">Explanation:</span>
                      <p class="explanation-text">{{ item.explanation }}</p>
                    </div>
                  </div>
                </div>
                <div class="card-footer">
                  <div class="review-info">
                    <span class="info-item note-item">📝 {{ item.noteTitle || 'N/A' }}</span>
                    <span class="info-item exam-item">📋 {{ item.sourceExamName || ('Test #' + item.sourceExamId) || 'N/A' }}</span>
                  </div>
                  <div class="rating-buttons">
                    <button
                      v-for="level in ratingLevels"
                      :key="level.value"
                      class="rating-btn"
                      :class="level.class"
                      @click.stop="handleExamWrongReview(item, level.value)"
                      :title="level.description"
                    >
                      {{ level.label }}
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="message" class="message" :class="messageType">
      {{ message }}
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { learningApi } from '../utils/learningApi'

const loading = ref(false)
const activeTab = ref('notes')
const noteItems = ref([])
const examWrongItems = ref([])
const completedToday = ref(0)
const totalCount = ref(0)
// Detailed statistics
const noteReviewCount = ref(0)
const examWrongReviewCount = ref(0)
const noteCompletedToday = ref(0)
const examWrongCompletedToday = ref(0)
// Initial totals (for ratio display)
const noteTotalCount = ref(0)
const examWrongTotalCount = ref(0)
const message = ref('')
const messageType = ref('success')

// Subject collapse state
const expandedSubjects = ref({})

const ratingLevels = [
  { value: 1, label: 'Forgot', class: 'rating-1', description: 'Completely forgot' },
  { value: 2, label: 'Very Vague', class: 'rating-2', description: 'Can barely recall' },
  { value: 3, label: 'Vague', class: 'rating-3', description: 'Can recall with effort' },
  { value: 4, label: 'Clear', class: 'rating-4', description: 'Can recall accurately' },
  { value: 5, label: 'Perfect', class: 'rating-5', description: 'Fully mastered' }
]

// Toggle subject collapse state
const toggleSubject = (subjectName) => {
  expandedSubjects.value[subjectName] = !expandedSubjects.value[subjectName]
}

// Check whether subject is expanded
const isSubjectExpanded = (subjectName) => {
  return expandedSubjects.value[subjectName] !== false
}

// Group wrong questions by subject
const examWrongItemsBySubject = computed(() => {
  const grouped = {}
  examWrongItems.value.forEach(item => {
    const subjectName = item.subjectName || 'Uncategorized'
    if (!grouped[subjectName]) {
      grouped[subjectName] = []
    }
    grouped[subjectName].push(item)
  })
  return grouped
})

// Completion rate
const completionRate = computed(() => {
  if (totalCount.value === 0) return 0
  return Math.round((completedToday.value / totalCount.value) * 100)
})

const getCurrentUserId = () => {
  const savedUser = localStorage.getItem('auth_user')
  if (savedUser) {
    try {
      const user = JSON.parse(savedUser)
      return user?.id || null
    } catch (e) {
      console.error('Failed to parse user:', e)
    }
  }
  return null
}

const showMessage = (msg, type = 'success') => {
  message.value = msg
  messageType.value = type
  setTimeout(() => {
    message.value = ''
  }, 3000)
}

const loadReviewData = async () => {
  const userId = getCurrentUserId()
  if (!userId) {
    showMessage('Please log in first', 'error')
    return
  }

  loading.value = true
  try {
    const noteData = await learningApi.getSmartReviewItemsByType(userId, 'note')
    const examWrongData = await learningApi.getSmartReviewItemsByType(userId, 'exam_wrong')
    
    noteItems.value = noteData.items || []
    examWrongItems.value = examWrongData.items || []
    
    noteReviewCount.value = noteData.totalCount || noteItems.value.length
    examWrongReviewCount.value = examWrongData.totalCount || examWrongItems.value.length
    
    completedToday.value = 0
    totalCount.value = noteReviewCount.value + examWrongReviewCount.value
    
    noteCompletedToday.value = 0
    examWrongCompletedToday.value = 0
    
    noteTotalCount.value = noteReviewCount.value
    examWrongTotalCount.value = examWrongReviewCount.value
    
    showMessage('Smart review order enabled - items sorted by priority', 'info')
  } catch (error) {
    console.error('Failed to load review data:', error)
    showMessage('Failed to load review data: ' + error.message, 'error')
  } finally {
    loading.value = false
  }
}

const handleNoteReview = async (item, response) => {
  const userId = getCurrentUserId()
  if (!userId) {
    showMessage('Please log in first', 'error')
    return
  }

  try {
    await learningApi.submitReview(
      userId,
      item.noteId,
      item.subjectId,
      item.noteTitle,
      item.contentSummary,
      response,
      item.pointIndex || 0
    )
    showMessage('Review recorded! Next review in ' + calculateNextInterval(response, item.intervalDays || 1, item.easeFactor || 2.5) + ' days.')
    noteItems.value = noteItems.value.filter(i => i.id !== item.id)
    completedToday.value++
    totalCount.value--
    noteCompletedToday.value++
    noteReviewCount.value = noteItems.value.length
  } catch (error) {
    console.error('Failed to submit review:', error)
    showMessage('Failed to submit review: ' + error.message, 'error')
  }
}

const handleExamWrongReview = async (item, response) => {
  const userId = getCurrentUserId()
  if (!userId) {
    showMessage('Please log in first', 'error')
    return
  }

  try {
    await learningApi.submitExamWrongReview(
      userId,
      item.noteId,
      item.questionId,
      response,
      item.id
    )
    showMessage('Wrong question review recorded! Next review in ' + calculateNextInterval(response, item.intervalDays || 1, item.easeFactor || 2.5) + ' days.')
    examWrongItems.value = examWrongItems.value.filter(i => i.id !== item.id)
    completedToday.value++
    totalCount.value--
    examWrongCompletedToday.value++
    examWrongReviewCount.value = examWrongItems.value.length
  } catch (error) {
    console.error('Failed to submit exam wrong review:', error)
    showMessage('Failed to submit review: ' + error.message, 'error')
  }
}

const calculateNextInterval = (response, currentInterval, easeFactor) => {
  let newInterval = currentInterval
  const quality = Math.max(0, Math.min(5, response))

  if (quality >= 3) {
    if (currentInterval === 0 || currentInterval === 1) {
      newInterval = 1
    } else if (currentInterval === 1) {
      newInterval = 6
    } else {
      newInterval = Math.round(currentInterval * easeFactor)
    }
  } else {
    newInterval = 1
  }

  return newInterval
}

onMounted(() => {
  loadReviewData()
})
</script>

<style scoped>
.review-page {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

.page-title {
  font-size: 28px;
  font-weight: 600;
  color: #1a1a2e;
  margin: 0 0 8px 0;
}

.page-subtitle {
  color: #666;
  margin: 0;
}

.review-stats {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 24px;
}

/* Main card: today's review overview */
.overview-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 16px;
  padding: 24px;
  color: white;
  box-shadow: 0 8px 24px rgba(102, 126, 234, 0.3);
}

.overview-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 20px;
}

.overview-icon {
  font-size: 20px;
}

.overview-title {
  font-size: 16px;
  font-weight: 600;
  opacity: 0.9;
}

.overview-stats {
  display: flex;
  justify-content: space-around;
  gap: 24px;
}

.overview-item {
  text-align: center;
}

.overview-label {
  display: block;
  font-size: 12px;
  opacity: 0.8;
  margin-bottom: 8px;
}

.overview-value {
  font-size: 32px;
  font-weight: 700;
}

.overview-value.total {
  color: #ffffff;
}

.overview-value.pending {
  color: #fbbf24;
}

/* Category cards container */
.category-cards {
  display: flex;
  gap: 16px;
}

.stat-card {
  flex: 1;
  background: white;
  border-radius: 12px;
  padding: 16px 24px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.stat-label {
  font-size: 14px;
  color: #666;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #1a1a2e;
}

/* Detailed review stats styles */
.review-detail {
  display: flex;
  align-items: baseline;
}

.review-done {
  font-size: 28px;
  font-weight: 700;
  color: #16a34a;
}

.review-separator {
  font-size: 20px;
  color: #999;
  margin: 0 4px;
}

.review-total {
  font-size: 20px;
  color: #666;
}

.tab-container {
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.tab-buttons {
  display: flex;
  border-bottom: 1px solid #eee;
}

.tab-btn {
  flex: 1;
  padding: 16px 24px;
  background: none;
  border: none;
  font-size: 15px;
  font-weight: 500;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.tab-btn:hover {
  background: #f5f5f5;
}

.tab-btn.active {
  color: #4f46e5;
  border-bottom: 2px solid #4f46e5;
  margin-bottom: -1px;
}

.tab-content {
  padding: 24px;
}

.loading {
  text-align: center;
  padding: 48px;
  color: #666;
}

.empty-state {
  text-align: center;
  padding: 48px;
  color: #666;
  background: #f9f9f9;
  border-radius: 8px;
}

.review-cards {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.review-card {
  border: 1px solid #eee;
  border-radius: 12px;
  overflow: hidden;
  transition: box-shadow 0.2s;
}

.review-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.card-header {
  padding: 12px 16px;
  background: #f9f9f9;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #eee;
}

.subject-badge,
.exam-badge {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 12px;
}

.subject-badge {
  background: #e0e7ff;
  color: #4338ca;
}

.exam-badge {
  background: #fee2e2;
  color: #dc2626;
}

.meta-item {
  font-size: 12px;
  color: #666;
}

.card-content {
  padding: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a2e;
  margin: 0 0 8px 0;
}

.card-summary {
  font-size: 14px;
  color: #666;
  margin: 0;
  line-height: 1.5;
}

.question-box {
  margin-top: 12px;
  padding: 12px;
  background: #f5f5f5;
  border-radius: 8px;
}

.question-stem {
  font-size: 14px;
  color: #333;
  margin: 0 0 12px 0;
  line-height: 1.5;
}

.answer-comparison {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
}

.answer-row {
  display: flex;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 6px;
}

.answer-row.wrong {
  background: #fee2e2;
}

.answer-row.correct {
  background: #dcfce7;
}

.answer-label {
  font-size: 12px;
  font-weight: 600;
  min-width: 100px;
}

.answer-row.wrong .answer-label {
  color: #dc2626;
}

.answer-row.correct .answer-label {
  color: #16a34a;
}

.answer-value {
  font-size: 14px;
  color: #333;
}

.explanation-box {
  background: #fffbeb;
  padding: 10px 12px;
  border-radius: 6px;
  border-left: 3px solid #f59e0b;
}

.explanation-label {
  font-size: 12px;
  font-weight: 600;
  color: #b45309;
}

.explanation-text {
  font-size: 13px;
  color: #333;
  margin: 4px 0 0 0;
  line-height: 1.5;
}

.card-footer {
  padding: 12px 16px;
  background: #f9f9f9;
  border-top: 1px solid #eee;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.review-info {
  display: flex;
  gap: 16px;
}

.info-item {
  font-size: 12px;
  color: #666;
}

.rating-buttons {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.rating-btn {
  min-width: 76px;
  height: 38px;
  padding: 0 12px;
  border: none;
  border-radius: 10px;
  background: white;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.06), inset 0 0 0 1px rgba(0, 0, 0, 0.06);
  white-space: nowrap;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
}

.rating-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.rating-btn:active {
  transform: translateY(0);
}

.rating-btn.rating-1 {
  background: linear-gradient(135deg, #ef4444 0%, #dc2626 100%);
  color: #ffffff;
}

.rating-btn.rating-2 {
  background: linear-gradient(135deg, #fb923c 0%, #ea580c 100%);
  color: #ffffff;
}

.rating-btn.rating-3 {
  background: linear-gradient(135deg, #facc15 0%, #ca8a04 100%);
  color: #ffffff;
}

.rating-btn.rating-4 {
  background: linear-gradient(135deg, #84cc16 0%, #65a30d 100%);
  color: #ffffff;
}

.rating-btn.rating-5 {
  background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
  color: #ffffff;
}

.message {
  position: fixed;
  bottom: 24px;
  left: 50%;
  transform: translateX(-50%);
  padding: 12px 24px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  animation: slideUp 0.3s ease;
}

.message.success {
  background: #dcfce7;
  color: #16a34a;
  border: 1px solid #86efac;
}

.message.error {
  background: #fee2e2;
  color: #dc2626;
  border: 1px solid #fca5a5;
}

.message.info {
  background: #dbeafe;
  color: #1d4ed8;
  border: 1px solid #93c5fd;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateX(-50%) translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
  }
}

/* Subject group styles */
.review-cards.grouped {
  gap: 24px;
}

.subject-group {
  border: 1px solid #eee;
  border-radius: 12px;
  overflow: hidden;
}

.subject-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  cursor: pointer;
  transition: background 0.2s;
}

.subject-header:hover {
  background: linear-gradient(135deg, #7c8eea 0%, #865ba2 100%);
}

.subject-header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.subject-title {
  font-size: 18px;
  font-weight: 600;
  margin: 0;
}

.subject-count {
  font-size: 14px;
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 12px;
}

.expand-icon {
  font-size: 12px;
  transition: transform 0.2s;
}

.subject-cards {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.subject-cards .review-card {
  border: 1px solid #f0f0f0;
}
</style>