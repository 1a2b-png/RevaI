const API_BASE = '/api/learning'

export const learningApi = {
  async getTodayReviewItems(userId) {
    const res = await fetch(`${API_BASE}/review/today?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return {
        items: data.data || [],
        completedToday: data.completedToday || 0,
        totalCount: data.totalCount || 0
      }
    }
    throw new Error(data.message || 'Failed to load review content')
  },

  async submitReview(userId, noteId, subjectId, noteTitle, contentSummary, response, pointIndex = 0) {
    const formData = new FormData()
    formData.append('userId', userId)
    formData.append('noteId', noteId)
    formData.append('subjectId', subjectId)
    formData.append('noteTitle', noteTitle)
    if (contentSummary) formData.append('contentSummary', contentSummary)
    formData.append('response', response)
    formData.append('pointIndex', pointIndex)

    const res = await fetch(`${API_BASE}/review`, {
      method: 'POST',
      body: formData
    })
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to submit review record')
  },

  async recordNoteView(userId, noteId, subjectId, noteTitle) {
    const formData = new FormData()
    formData.append('userId', userId)
    formData.append('noteId', noteId)
    formData.append('subjectId', subjectId)
    formData.append('noteTitle', noteTitle)

    const res = await fetch(`${API_BASE}/view`, {
      method: 'POST',
      body: formData
    })
    const data = await res.json()
    if (!data.success) {
      throw new Error(data.message || 'Failed to record view')
    }
  },

  async getWeeklyStats(userId, days = 7) {
    const res = await fetch(`${API_BASE}/stats/weekly?userId=${userId}&days=${days}`)
    const data = await res.json()
    if (data.success) {
      return data.data || []
    }
    throw new Error(data.message || 'Failed to load statistics')
  },

  async getStatistics(userId) {
    const res = await fetch(`${API_BASE}/stats/overview?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load statistics')
  },

  async getSubjectProgress(userId, subjectId, totalNotes) {
    const res = await fetch(`${API_BASE}/progress/${subjectId}?userId=${userId}&totalNotes=${totalNotes}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load progress')
  },

  async getTodayReviewWithCategories(userId) {
    const res = await fetch(`${API_BASE}/review/today?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return {
        noteItems: data.noteItems || [],
        examWrongItems: data.examWrongItems || [],
        completedToday: data.completedToday || 0,
        totalCount: data.totalCount || 0
      }
    }
    throw new Error(data.message || 'Failed to load review content')
  },

  async getNoteReviewItems(userId) {
    const res = await fetch(`${API_BASE}/review/notes?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return {
        items: data.data || [],
        totalCount: data.totalCount || 0
      }
    }
    throw new Error(data.message || 'Failed to load note review content')
  },

  async getExamWrongReviewItems(userId) {
    const res = await fetch(`${API_BASE}/review/exam-wrongs?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return {
        items: data.data || [],
        totalCount: data.totalCount || 0
      }
    }
    throw new Error(data.message || 'Failed to load wrong question review')
  },

  async submitExamWrongReview(userId, noteId, questionId, response, recordId) {
    const formData = new FormData()
    formData.append('userId', userId)
    if (noteId !== undefined && noteId !== null) formData.append('noteId', noteId)
    if (questionId !== undefined && questionId !== null) formData.append('questionId', questionId)
    if (recordId !== undefined && recordId !== null) formData.append('recordId', recordId)
    formData.append('response', response)

    const res = await fetch(`${API_BASE}/review/exam-wrong/submit`, {
      method: 'POST',
      body: formData
    })
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to submit wrong question review')
  },

  async getSmartReviewItems(userId) {
    const res = await fetch(`${API_BASE}/review/smart?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return {
        items: data.data || [],
        totalCount: data.totalCount || 0
      }
    }
    throw new Error(data.message || 'Failed to load smart review content')
  },

  async getSmartReviewItemsByType(userId, type) {
    const res = await fetch(`${API_BASE}/review/smart/${type}?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return {
        items: data.data || [],
        totalCount: data.totalCount || 0
      }
    }
    throw new Error(data.message || 'Failed to load smart review content')
  },

  async getLearningHeatmap(userId, days = 90) {
    const res = await fetch(`${API_BASE}/stats/heatmap?userId=${userId}&days=${days}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load heatmap data')
  },

  async getMultiTimeframeStats(userId, days = 30) {
    const res = await fetch(`${API_BASE}/stats/multi-timeframe?userId=${userId}&days=${days}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load multi-timeframe stats')
  },

  async getKnowledgeRadarData(userId) {
    const res = await fetch(`${API_BASE}/stats/knowledge-radar?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load knowledge mastery data')
  },

  async getReviewCalendar(userId, startDate, endDate) {
    const res = await fetch(`${API_BASE}/stats/review-calendar?userId=${userId}&startDate=${startDate}&endDate=${endDate}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load review calendar data')
  }
}