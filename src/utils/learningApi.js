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
    throw new Error(data.message || '获取复习内容失败')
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
    throw new Error(data.message || '提交复习记录失败')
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
      throw new Error(data.message || '记录浏览失败')
    }
  },

  async getWeeklyStats(userId, days = 7) {
    const res = await fetch(`${API_BASE}/stats/weekly?userId=${userId}&days=${days}`)
    const data = await res.json()
    if (data.success) {
      return data.data || []
    }
    throw new Error(data.message || '获取统计数据失败')
  },

  async getStatistics(userId) {
    const res = await fetch(`${API_BASE}/stats/overview?userId=${userId}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || '获取统计数据失败')
  },

  async getSubjectProgress(userId, subjectId, totalNotes) {
    const res = await fetch(`${API_BASE}/progress/${subjectId}?userId=${userId}&totalNotes=${totalNotes}`)
    const data = await res.json()
    if (data.success) {
      return data.data
    }
    throw new Error(data.message || '获取进度失败')
  }
}
