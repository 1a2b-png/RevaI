<template>
  <div class="review-page">
    <div class="review-header">
      <h2 class="page-title">Smart Review</h2>
      <p class="page-subtitle">Based on memory forgetting curve, push today's review content</p>
    </div>

    <div class="review-stats">
      <div class="stat-card">
        <div class="stat-icon">📚</div>
        <div class="stat-info">
          <div class="stat-value">{{ noteReviewCount }}</div>
          <div class="stat-label">Note Review</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">❌</div>
        <div class="stat-info">
          <div class="stat-value">{{ examWrongReviewCount }}</div>
          <div class="stat-label">Wrong Question</div>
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
          📖 Note Review ({{ noteReviewCount }})
        </button>
        <button
          class="tab-btn"
          :class="{ active: activeTab === 'exam-wrongs' }"
          @click="activeTab = 'exam-wrongs'"
        >
          ❌ Wrong Question ({{ examWrongReviewCount }})
        </button>
      </div>

      <div v-if="activeTab === 'notes'" class="tab-content">
        <div v-if="noteReviewItems.length > 0" class="review-content">
          <h3 class="section-title">Select Subject to Review</h3>
          <div class="subject-selector">
            <button
              v-for="group in noteGroupedItems"
              :key="group.subjectId"
              class="subject-btn"
              :class="{ active: selectedSubjectId === group.subjectId }"
              @click="selectedSubjectId = group.subjectId"
            >
              {{ group.subjectName }} ({{ group.items.length }})
            </button>
          </div>

          <div class="review-cards">
            <div
              v-for="item in currentSubjectItems"
              :key="item.id"
              class="review-card"
            >
              <div class="card-content">
                <h4 class="card-title">{{ item.noteTitle }}</h4>
                <p class="content-summary">{{ item.contentSummary || 'No content available' }}</p>
              </div>

              <div class="card-meta">
                <span class="meta-item">Review Count: {{ item.reviewCount || 1 }}</span>
                <span class="meta-item">Next Review: {{ formatNextReview(item.nextReviewDate) }}</span>
              </div>

              <div class="card-actions">
                <div class="rating-buttons">
                  <button
                    v-for="level in ratingLevels"
                    :key="level.value"
                    class="rating-btn"
                    :class="level.class"
                    @click="handleNoteReview(item, level.value)"
                  >
                    {{ level.label }}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <div class="empty-icon">🎉</div>
          <h3 class="empty-title">Note Review Completed</h3>
          <p class="empty-desc">No notes to review today!</p>
        </div>
      </div>

      <div v-if="activeTab === 'exam-wrongs'" class="tab-content">
        <div v-if="examWrongItems.length > 0" class="review-content">
          <h3 class="section-title">Review Your Wrong Questions</h3>

          <div class="review-cards">
            <div
              v-for="item in examWrongItems"
              :key="item.id"
              class="review-card exam-wrong-card"
            >
              <div class="card-header">
                <span class="exam-badge">Exam Wrong Question</span>
                <span class="meta-item">Review Count: {{ item.reviewCount || 1 }}</span>
              </div>
              <div class="card-content">
                <h4 class="card-title">{{ item.noteTitle }}</h4>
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

              <div class="card-actions">
                <div class="rating-buttons">
                  <button
                    v-for="level in ratingLevels"
                    :key="level.value"
                    class="rating-btn"
                    :class="level.class"
                    @click="handleExamWrongReview(item, level.value)"
                  >
                    {{ level.label }}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <div class="empty-icon">✅</div>
          <h3 class="empty-title">No Wrong Questions</h3>
          <p class="empty-desc">Great job! You have no wrong questions to review.</p>
        </div>
      </div>
    </div>

    <div class="learning-tips">
      <h3 class="tips-title">💡 Learning Tips</h3>
      <ul class="tips-list">
        <li>Regular daily review effectively strengthens memory</li>
        <li>Review intervals gradually increase based on the forgetting curve</li>
        <li>Accurately assess your mastery level, it affects next review time</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { learningApi } from '../utils/learningApi'

const noteReviewItems = ref([])
const examWrongItems = ref([])
const currentUserId = ref(1)
const selectedSubjectId = ref(null)
const activeTab = ref('notes')

const ratingLevels = [
  { value: 1, label: 'Forgot', class: 'rating-poor' },
  { value: 3, label: 'Vague', class: 'rating-medium' },
  { value: 4, label: 'Remember', class: 'rating-good' },
  { value: 5, label: 'Mastered', class: 'rating-excellent' }
]

const noteReviewCount = computed(() => noteReviewItems.value.length)
const examWrongReviewCount = computed(() => examWrongItems.value.length)

const noteGroupedItems = computed(() => {
  const groups = {}
  noteReviewItems.value.forEach(item => {
    if (!groups[item.subjectId]) {
      groups[item.subjectId] = {
        subjectId: item.subjectId,
        subjectName: item.subjectName || 'Unknown Subject',
        items: []
      }
    }
    groups[item.subjectId].items.push(item)
  })
  const result = Object.values(groups)
  if (result.length > 0 && !selectedSubjectId.value) {
    selectedSubjectId.value = result[0].subjectId
  }
  return result
})

const currentSubjectItems = computed(() => {
  const group = noteGroupedItems.value.find(g => g.subjectId === selectedSubjectId.value)
  return group ? group.items : []
})

const formatNextReview = (dateStr) => {
  if (!dateStr) return 'Unknown'
  const date = new Date(dateStr)
  const today = new Date()
  const diff = Math.ceil((date - today) / (1000 * 60 * 60 * 24))

  if (diff === 0) return 'Today'
  if (diff === 1) return 'Tomorrow'
  if (diff < 7) return `${diff} days`
  return date.toLocaleDateString('en-US')
}

const loadReviewItems = async () => {
  try {
    const result = await learningApi.getTodayReviewWithCategories(currentUserId.value)
    noteReviewItems.value = result.noteItems
    examWrongItems.value = result.examWrongItems
    selectedSubjectId.value = null
  } catch (error) {
    console.error('Failed to load review items:', error)
    noteReviewItems.value = []
    examWrongItems.value = []
    selectedSubjectId.value = null
  }
}

const handleNoteReview = async (item, response) => {
  try {
    await learningApi.submitReview(
      currentUserId.value,
      item.noteId,
      item.subjectId,
      item.noteTitle,
      item.contentSummary,
      response,
      item.pointIndex || 0
    )
    await loadReviewItems()
    alert('Review saved!')
  } catch (error) {
    console.error('Failed to submit review:', error)
    alert('Save failed: ' + error.message)
  }
}

const handleExamWrongReview = async (item, response) => {
  try {
    await learningApi.submitExamWrongReview(
      currentUserId.value,
      item.noteId,
      item.questionId,
      response
    )
    await loadReviewItems()
    alert('Wrong question review saved!')
  } catch (error) {
    console.error('Failed to submit exam wrong review:', error)
    alert('Save failed: ' + error.message)
  }
}

onMounted(() => {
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
  loadReviewItems()
})
</script>

<style scoped>
.review-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.review-header {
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

.review-stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.stat-card {
  background-color: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  font-size: 32px;
}

.stat-info {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #1976d2;
}

.stat-label {
  font-size: 13px;
  color: #666;
}

.tab-container {
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.tab-buttons {
  display: flex;
  border-bottom: 1px solid #eee;
}

.tab-btn {
  flex: 1;
  padding: 16px;
  border: none;
  background: none;
  font-size: 14px;
  font-weight: 500;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.tab-btn:hover {
  background-color: #f5f5f5;
}

.tab-btn.active {
  color: #1976d2;
  border-bottom: 2px solid #1976d2;
  margin-bottom: -1px;
}

.tab-content {
  padding: 24px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0 0 16px;
}

.subject-selector {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.subject-btn {
  padding: 10px 20px;
  border: 2px solid #e0e0e0;
  border-radius: 20px;
  background-color: #fff;
  font-size: 14px;
  font-weight: 500;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.subject-btn:hover {
  border-color: #1976d2;
  color: #1976d2;
}

.subject-btn.active {
  border-color: #1976d2;
  background-color: #1976d2;
  color: #fff;
}

.review-cards {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.review-card {
  background-color: #fafafa;
  padding: 20px;
  border-radius: 8px;
  border: 1px solid #eee;
}

.exam-wrong-card {
  border-left: 4px solid #ff5722;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.exam-badge {
  background-color: #ff5722;
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0 0 12px;
}

.card-meta {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #eee;
}

.meta-item {
  font-size: 12px;
  color: #999;
}

.card-content {
  margin-bottom: 16px;
}

.content-summary {
  font-size: 15px;
  color: #555;
  line-height: 1.7;
  margin: 0;
  padding: 12px;
  background-color: #fff;
  border-radius: 6px;
  border-left: 4px solid #1976d2;
}

.question-box {
  background-color: #fff;
  padding: 16px;
  border-radius: 8px;
  margin-top: 12px;
}

.question-stem {
  font-size: 15px;
  color: #333;
  margin: 0 0 16px;
  font-weight: 500;
}

.answer-comparison {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
}

.answer-row {
  display: flex;
  gap: 12px;
  padding: 8px 12px;
  border-radius: 4px;
}

.answer-row.wrong {
  background-color: #ffebee;
}

.answer-row.correct {
  background-color: #e8f5e9;
}

.answer-label {
  font-size: 12px;
  font-weight: 500;
  color: #666;
  min-width: 100px;
}

.answer-value {
  font-size: 14px;
  font-weight: 500;
}

.answer-row.wrong .answer-value {
  color: #c62828;
}

.answer-row.correct .answer-value {
  color: #2e7d32;
}

.explanation-box {
  background-color: #fff3e0;
  padding: 12px;
  border-radius: 4px;
  margin-top: 12px;
}

.explanation-label {
  font-size: 12px;
  font-weight: 500;
  color: #e65100;
}

.explanation-text {
  font-size: 13px;
  color: #555;
  margin: 8px 0 0;
}

.card-actions {
  padding-top: 12px;
}

.rating-buttons {
  display: flex;
  gap: 8px;
}

.rating-btn {
  flex: 1;
  padding: 10px 12px;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.rating-poor {
  background-color: #ffebee;
  color: #c62828;
}

.rating-poor:hover {
  background-color: #ffcdd2;
}

.rating-medium {
  background-color: #fff3e0;
  color: #ef6c00;
}

.rating-medium:hover {
  background-color: #ffe0b2;
}

.rating-good {
  background-color: #e3f2fd;
  color: #1565c0;
}

.rating-good:hover {
  background-color: #bbdefb;
}

.rating-excellent {
  background-color: #e8f5e9;
  color: #2e7d32;
}

.rating-excellent:hover {
  background-color: #c8e6c9;
}

.empty-state {
  padding: 48px;
  text-align: center;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.empty-title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
  margin: 0 0 8px;
}

.empty-desc {
  font-size: 14px;
  color: #666;
  margin: 0;
}

.learning-tips {
  background-color: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.tips-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin: 0 0 12px;
}

.tips-list {
  margin: 0;
  padding-left: 20px;
}

.tips-list li {
  font-size: 13px;
  color: #666;
  margin-bottom: 6px;
}

.tips-list li:last-child {
  margin-bottom: 0;
}
</style>