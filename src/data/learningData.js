const LEARNING_RECORDS_KEY = 'revai-learning-records'
const NOTE_VIEWS_KEY = 'revai-note-views'

const SM2_ALGORITHM = {
  INITIAL_EASE_FACTOR: 2.5,
  INITIAL_INTERVAL: 1,
  MIN_EASE_FACTOR: 1.3,
  EASY_BONUS: 0.15,
  HARD_PENALTY: -0.2,
  MIN_RESPONSE: 0,
  MAX_RESPONSE: 5
}

export const LearningRecord = {
  createNoteView(noteId, subjectId, noteTitle) {
    return {
      id: Date.now().toString(),
      noteId,
      subjectId,
      noteTitle,
      viewedAt: new Date().toISOString(),
      duration: 0
    }
  },

  createReviewRecord(noteId, subjectId, noteTitle, contentSummary, response) {
    const quality = Math.max(SM2_ALGORITHM.MIN_RESPONSE, Math.min(SM2_ALGORITHM.MAX_RESPONSE, response))
    let easeFactor = SM2_ALGORITHM.INITIAL_EASE_FACTOR
    let interval = SM2_ALGORITHM.INITIAL_INTERVAL

    if (quality >= 3) {
      if (interval === 0) {
        interval = 1
      } else if (interval === 1) {
        interval = 6
      } else {
        interval = Math.round(interval * easeFactor)
      }
      easeFactor = easeFactor + SM2_ALGORITHM.EASY_BONUS * (quality - 3)
    } else {
      interval = 1
      easeFactor = easeFactor + SM2_ALGORITHM.HARD_PENALTY
    }

    easeFactor = Math.max(SM2_ALGORITHM.MIN_EASE_FACTOR, easeFactor)

    const nextReviewDate = new Date()
    nextReviewDate.setDate(nextReviewDate.getDate() + interval)

    return {
      id: Date.now().toString(),
      noteId,
      subjectId,
      noteTitle,
      contentSummary,
      response: quality,
      easeFactor,
      interval,
      lastReviewDate: new Date().toISOString(),
      nextReviewDate: nextReviewDate.toISOString(),
      reviewCount: 1
    }
  },

  updateReviewRecord(existingRecord, response) {
    const quality = Math.max(SM2_ALGORITHM.MIN_RESPONSE, Math.min(SM2_ALGORITHM.MAX_RESPONSE, response))
    let easeFactor = parseFloat(existingRecord.easeFactor) || SM2_ALGORITHM.INITIAL_EASE_FACTOR
    let interval = parseInt(existingRecord.interval) || SM2_ALGORITHM.INITIAL_INTERVAL

    if (quality >= 3) {
      if (interval === 0) {
        interval = 1
      } else if (interval === 1) {
        interval = 6
      } else {
        interval = Math.round(interval * easeFactor)
      }
      easeFactor = easeFactor + SM2_ALGORITHM.EASY_BONUS * (quality - 3)
    } else {
      interval = 1
      easeFactor = easeFactor + SM2_ALGORITHM.HARD_PENALTY
    }

    easeFactor = Math.max(SM2_ALGORITHM.MIN_EASE_FACTOR, easeFactor)

    const nextReviewDate = new Date()
    nextReviewDate.setDate(nextReviewDate.getDate() + interval)

    return {
      ...existingRecord,
      response: quality,
      easeFactor,
      interval,
      lastReviewDate: new Date().toISOString(),
      nextReviewDate: nextReviewDate.toISOString(),
      reviewCount: (existingRecord.reviewCount || 1) + 1
    }
  }
}

export const StorageManager = {
  getLearningRecords() {
    try {
      const stored = localStorage.getItem(LEARNING_RECORDS_KEY)
      return stored ? JSON.parse(stored) : []
    } catch (e) {
      console.warn('Failed to load learning records', e)
      return []
    }
  },

  saveLearningRecords(records) {
    try {
      localStorage.setItem(LEARNING_RECORDS_KEY, JSON.stringify(records))
    } catch (e) {
      console.warn('Failed to save learning records', e)
    }
  },

  addLearningRecord(record) {
    const records = this.getLearningRecords()
    records.push(record)
    this.saveLearningRecords(records)
    return records
  },

  updateLearningRecord(noteId, updatedRecord) {
    const records = this.getLearningRecords()
    const index = records.findIndex(r => r.noteId === noteId)
    if (index !== -1) {
      records[index] = updatedRecord
      this.saveLearningRecords(records)
    }
    return records
  },

  getNoteViews() {
    try {
      const stored = localStorage.getItem(NOTE_VIEWS_KEY)
      return stored ? JSON.parse(stored) : {}
    } catch (e) {
      console.warn('Failed to load note views', e)
      return {}
    }
  },

  saveNoteViews(views) {
    try {
      localStorage.setItem(NOTE_VIEWS_KEY, JSON.stringify(views))
    } catch (e) {
      console.warn('Failed to save note views', e)
    }
  },

  recordNoteView(noteId, subjectId, noteTitle) {
    const views = this.getNoteViews()
    if (!views[noteId]) {
      views[noteId] = {
        noteId,
        subjectId,
        noteTitle,
        viewCount: 0,
        firstViewedAt: null,
        lastViewedAt: null
      }
    }
    views[noteId].viewCount++
    views[noteId].lastViewedAt = new Date().toISOString()
    if (!views[noteId].firstViewedAt) {
      views[noteId].firstViewedAt = views[noteId].lastViewedAt
    }
    this.saveNoteViews(views)
    return views
  },

  getTodayReviewItems() {
    const records = this.getLearningRecords()
    const today = new Date().toDateString()
    
    return records.filter(record => {
      if (!record.nextReviewDate) return false
      const nextDate = new Date(record.nextReviewDate)
      return nextDate.toDateString() <= today
    }).sort((a, b) => {
      return new Date(a.nextReviewDate) - new Date(b.nextReviewDate)
    })
  },

  getWeeklyLearningStats(days = 7) {
    const records = this.getLearningRecords()
    const views = this.getNoteViews()
    
    const stats = []
    const today = new Date()
    
    for (let i = days - 1; i >= 0; i--) {
      const date = new Date(today)
      date.setDate(date.getDate() - i)
      const dateStr = date.toDateString()
      
      const dayRecords = records.filter(r => {
        if (!r.lastReviewDate) return false
        return new Date(r.lastReviewDate).toDateString() === dateStr
      })
      
      const dayViews = Object.values(views).filter(v => {
        if (!v.lastViewedAt) return false
        return new Date(v.lastViewedAt).toDateString() === dateStr
      })
      
      stats.push({
        date: date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' }),
        fullDate: dateStr,
        learningCount: dayViews.length,
        reviewCount: dayRecords.length
      })
    }
    
    return stats
  },

  getSubjectProgress(subjectId, subjectNotes) {
    const views = this.getNoteViews()
    const totalNotes = subjectNotes.length || 0
    const viewedNotes = subjectNotes.filter(note => views[note.id]).length
    
    return {
      subjectId,
      totalNotes,
      viewedNotes,
      progress: totalNotes > 0 ? Math.round((viewedNotes / totalNotes) * 100) : 0
    }
  },

  getAllSubjectProgress(subjects) {
    const views = this.getNoteViews()
    
    return subjects.map(subject => {
      const totalNotes = subject.notes?.length || 0
      const viewedNotes = subject.notes?.filter(note => views[note.id])?.length || 0
      
      return {
        subjectId: subject.id,
        subjectName: subject.name,
        totalNotes,
        viewedNotes,
        progress: totalNotes > 0 ? Math.round((viewedNotes / totalNotes) * 100) : 0
      }
    }).sort((a, b) => b.totalNotes - a.totalNotes)
  }
}
