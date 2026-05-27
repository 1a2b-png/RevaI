const API_BASE = '/api'

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toISOString().split('T')[0]
}

export const transformSubject = (subject) => {
  return {
    id: subject.id,
    name: subject.name,
    description: subject.description || '',
    visibility: subject.visibility || 'private',
    userId: subject.userId || subject.user_id,
    sourceSubjectId: subject.sourceSubjectId || subject.source_subject_id,
    clonedByCurrentUser: Boolean(subject.clonedByCurrentUser || subject.cloned_by_current_user),
    clonedSubjectId: subject.clonedSubjectId || subject.cloned_subject_id,
    creatorUsername: subject.creatorUsername || subject.creator_username,
    notes: (subject.notes || []).map(transformNote)
  }
}

export const transformNote = (note) => {
  return {
    id: note.id,
    title: note.title,
    content: note.content || '',
    subjectId: note.subjectId,
    userId: note.userId,
    groupId: note.groupId,
    isLocked: note.isLocked,
    lockedByUserId: note.lockedByUserId,
    lockedAt: note.lockedAt,
    updatedAt: formatDate(note.updateTime || note.updatedAt)
  }
}

export const api = {

  getSubjects: async (userId) => {
    const res = await fetch(`${API_BASE}/subjects?userId=${userId}`)
    const data = await res.json()
    if (data.success && data.data) {
      return data.data.map(transformSubject)
    }
    return []
  },

  getSubjectsSeparated: async (userId) => {
    const res = await fetch(`${API_BASE}/subjects?userId=${userId}&separated=true`)
    const data = await res.json()
    if (data.success && data.data) {
      return {
        personal: (data.data.personal || []).map(transformSubject),
        group: (data.data.group || []).map(transformSubject)
      }
    }
    return { personal: [], group: [] }
  },

  getSubjectById: async (id) => {
    const res = await fetch(`${API_BASE}/subjects/${id}`)
    const data = await res.json()
    if (data.success && data.data) {
      return transformSubject(data.data)
    }
    return null
  },

  createSubject: async (subject) => {
    const res = await fetch(`${API_BASE}/subjects`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(subject)
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformSubject(data.data)
    }
    throw new Error(data.message || 'Failed to create')
  },

  updateSubject: async (id, subject) => {
    const res = await fetch(`${API_BASE}/subjects/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(subject)
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformSubject(data.data)
    }
    throw new Error(data.message || 'Failed to update')
  },

  deleteSubject: async (id) => {
    const res = await fetch(`${API_BASE}/subjects/${id}`, {
      method: 'DELETE'
    })
    const data = await res.json()
    if (!data.success) {
      throw new Error(data.message || 'Failed to delete')
    }
  },

  cloneSubject: async (subjectId, userId) => {
    const res = await fetch(`${API_BASE}/subjects/${subjectId}/clone?userId=${userId}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' }
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformSubject(data.data)
    }
    throw new Error(data.message || 'Failed to clone subject')
  },

  getNoteById: async (id) => {
    const res = await fetch(`${API_BASE}/notes/${id}`)
    const data = await res.json()
    if (data.success && data.data) {
      return transformNote(data.data)
    }
    return null
  },

  createNote: async (note, userId) => {
    const url = userId
      ? `${API_BASE}/notes?userId=${userId}`
      : `${API_BASE}/notes`
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(note)
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformNote(data.data)
    }
    throw new Error(data.message || 'Failed to create')
  },

  updateNote: async (id, note, userId) => {
    const url = userId
      ? `${API_BASE}/notes/${id}?userId=${userId}`
      : `${API_BASE}/notes/${id}`

    const res = await fetch(url, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(note)
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformNote(data.data)
    }
    throw new Error(data.message || 'Failed to update')
  },

  updateNoteWithHistory: async (id, note, userId, editorUsername) => {
    const res = await fetch(`${API_BASE}/notes/${id}/with-history?userId=${userId}&editorUsername=${encodeURIComponent(editorUsername || 'Unknown')}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(note)
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformNote(data.data)
    }
    throw new Error(data.message || 'Failed to update note')
  },

  deleteNote: async (id, userId) => {
    const url = userId
      ? `${API_BASE}/notes/${id}?userId=${userId}`
      : `${API_BASE}/notes/${id}`
    const res = await fetch(url, {
      method: 'DELETE'
    })
    const data = await res.json()
    if (!data.success) {
      throw new Error(data.message || 'Failed to delete')
    }
  },

  uploadAndCreateNote: async (subjectId, noteName, files, userId) => {
    const formData = new FormData()
    formData.append('subjectId', subjectId)
    formData.append('noteName', noteName)
    formData.append('userId', userId)
    if (files && files.length > 0) {
      Array.from(files).forEach(file => {
        formData.append('files', file)
      })
    }

    const res = await fetch(`${API_BASE}/notes/upload`, {
      method: 'POST',
      body: formData
    })
    const data = await res.json()
    if (data.success && data.data) {
      return transformNote(data.data)
    }
    throw new Error(data.message || 'Failed to upload')
  },

  getUserProfile: async (userId) => {
    const res = await fetch(`${API_BASE}/users/profile?userId=${userId}`)
    const data = await res.json()
    if (data.success && data.user) {
      return data.user
    }
    throw new Error(data.message || 'Failed to load user info')
  },

  updateUserProfile: async (userId, userInfo) => {
    const res = await fetch(`${API_BASE}/users/profile?userId=${userId}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(userInfo)
    })
    const data = await res.json()
    if (data.success && data.user) {
      return data.user
    }
    throw new Error(data.message || 'Failed to update user info')
  },

  searchPublicSubjects: async (keyword) => {
    if (!keyword || !keyword.trim()) {
      return []
    }
    const res = await fetch(`${API_BASE}/subjects/search?keyword=${encodeURIComponent(keyword.trim())}`)
    const data = await res.json()
    if (data.success && data.data) {
      return data.data.map(transformSubject)
    }
    return []
  },

  getPublicSubjects: async (userId) => {
    try {
      const query = userId
        ? `visibility=public&userId=${encodeURIComponent(userId)}`
        : 'visibility=public'
      const res = await fetch(`${API_BASE}/subjects?${query}`)
      if (!res.ok) {
        const errorData = await res.json().catch(() => ({ message: `HTTP ${res.status}` }))
        throw new Error(errorData.message || `HTTP ${res.status}`)
      }
      const data = await res.json()
      if (data.success && data.data) {
        return data.data.map(subject => ({
          ...transformSubject(subject),
          creatorUsername: subject.creatorUsername || ''
        }))
      }
      return []
    } catch (error) {
      console.error('Failed to fetch public subjects:', error)
      throw error
    }
  },

  getUserGroups: async (userId) => {
    const res = await fetch(`${API_BASE}/groups?userId=${userId}`)
    const data = await res.json()
    if (data.success && data.data) {
      return data.data.map(group => ({
        id: group.id,
        name: group.name,
        creatorId: group.creatorId,
        memberCount: group.memberIds ? group.memberIds.length : 0,
        createTime: formatDate(group.createTime),
        updateTime: formatDate(group.updateTime)
      }))
    }
    return []
  },

  getGroupSharedSubject: async (groupId) => {
    try {
      const res = await fetch(`${API_BASE}/groups/${groupId}/subject`)
      const data = await res.json()
      if (data.success && data.data) {
        return transformSubject(data.data)
      }
      return null
    } catch (error) {
      console.error('Failed to get group shared subject:', error)
      return null
    }
  },

  createGroupSharedSubject: async (groupId, subject) => {
    try {
      const res = await fetch(`${API_BASE}/groups/${groupId}/subject`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(subject)
      })
      const data = await res.json()
      if (data.success && data.data) {
        return transformSubject(data.data)
      }
      throw new Error(data.message || 'Failed to create')
    } catch (error) {
      console.error('Failed to create group shared subject:', error)
      throw error
    }
  },

  uploadAvatar: async (userId, file) => {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('userId', userId.toString())
    const res = await fetch(`${API_BASE}/users/avatar?userId=${userId}`, {
      method: 'POST',
      body: formData
    })
    const data = await res.json()
    if (data.success && data.avatarUrl) {
      return data.avatarUrl
    }
    throw new Error(data.message || 'Failed to upload avatar')
  },

  getExamByNoteId: async (noteId, userId) => {
    const res = await fetch(`${API_BASE}/exams?noteId=${noteId}&userId=${userId}`)
    const data = await res.json()
    if (data.success && data.data) {
      return data.data
    }
    return null
  },

  getExamsByNoteId: async (noteId, userId) => {
    const res = await fetch(`${API_BASE}/exams?noteId=${noteId}&userId=${userId}&all=true`)
    const data = await res.json()
    if (data.success && data.data) {
      return Array.isArray(data.data) ? data.data : [data.data]
    }
    return []
  },

  getExamById: async (examId) => {
    const res = await fetch(`${API_BASE}/exams/${examId}`)
    const data = await res.json()
    if (data.success && data.data) {
      return data.data
    }
    throw new Error(data.message || 'Failed to load exam')
  },

  generateExam: async (noteId, userId, noteContent, questionCount = 8, difficulty = 'medium', selectedTypes = ['single', 'true-false', 'open'], examName = null) => {
    const res = await fetch(`${API_BASE}/exams/generate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ noteId, userId, noteContent, questionCount, difficulty, selectedTypes, examName })
    })
    const data = await res.json()
    if (data.success && data.questions) {
      return { exam: data.data, questions: data.questions }
    }
    throw new Error(data.message || 'Failed to generate exam')
  },

  deleteExam: async (examId, userId) => {
    const res = await fetch(`${API_BASE}/exams/${examId}?userId=${userId}`, { method: 'DELETE' })
    const data = await res.json()
    if (!data.success) throw new Error(data.message || 'Failed to delete exam')
  },

  getExamAttempts: async (examId, userId) => {
    const res = await fetch(`${API_BASE}/exams/${examId}/attempts?userId=${userId}`)
    const data = await res.json()
    if (data.success && data.data) return Array.isArray(data.data) ? data.data : []
    return []
  },

  getExamAnswers: async (examId, userId, attemptId) => {
    const res = await fetch(`${API_BASE}/exams/${examId}/answers?userId=${userId}&attemptId=${attemptId || ''}`)
    const data = await res.json()
    if (data.success && data.data) {
      const answers = {}
      if (Array.isArray(data.data)) {
        data.data.forEach(item => { answers[item.questionId] = item.answer })
      }
      return answers
    }
    return {}
  },

  saveExamAnswers: async (examId, userId, answers, attemptId = null) => {
    const res = await fetch(`${API_BASE}/exams/${examId}/answers?userId=${userId}${attemptId ? `&attemptId=${attemptId}` : ''}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ answers })
    })
    const data = await res.json()
    if (!data.success) throw new Error(data.message || 'Failed to save answers')
    return data.attemptId || null
  },

  submitExam: async (examId, userId, answers, attemptId = null) => {
    const res = await fetch(`${API_BASE}/exams/${examId}/submit?userId=${userId}${attemptId ? `&attemptId=${attemptId}` : ''}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ answers })
    })
    const data = await res.json()
    if (data.success) return { totalScore: data.totalScore, maxScore: data.maxScore, percentage: data.percentage, attemptId: data.attemptId || attemptId }
    throw new Error(data.message || 'Failed to submit exam')
  },

  getReviewExams: async (userId, limit = 5) => {
    const res = await fetch(`${API_BASE}/exams/review?userId=${userId}&limit=${limit}`)
    const data = await res.json()
    if (!data.success) throw new Error(data.message || 'Failed to load review questions')
    return data.data || []
  },

  // ===== 群组笔记编辑功能 - 新增 API =====

  checkNotePermission: async (noteId, userId) => {
    const res = await fetch(`${API_BASE}/notes/${noteId}/permission?userId=${userId}`)
    const data = await res.json()
    return data
  },

  lockNote: async (noteId, userId) => {
    const res = await fetch(`${API_BASE}/notes/${noteId}/lock?userId=${userId}`, { method: 'POST' })
    const data = await res.json()
    return data
  },

  unlockNote: async (noteId) => {
    const res = await fetch(`${API_BASE}/notes/${noteId}/unlock`, { method: 'POST' })
    const data = await res.json()
    return data
  },

  getNoteHistory: async (noteId) => {
    const res = await fetch(`${API_BASE}/notes/${noteId}/history`)
    const data = await res.json()
    if (data.success && data.data) return data.data
    return []
  },

  updateNoteWithHistory: async (noteId, note, userId, editorUsername) => {
    const res = await fetch(
      `${API_BASE}/notes/${noteId}/with-history?userId=${userId}&editorUsername=${encodeURIComponent(editorUsername)}`,
      {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(note)
      }
    )
    const data = await res.json()
    if (data.success && data.data) return transformNote(data.data)
    throw new Error(data.message || 'Failed to update')
  },

  getNotesByGroupId: async (groupId) => {
    const res = await fetch(`${API_BASE}/notes/group/${groupId}`)
    const data = await res.json()
    if (data.success && data.data) return data.data.map(transformNote)
    return []
  },

  // 群组笔记共享功能 - 已有API
  checkGroupNotePermission: async (groupId, noteId, userId) => {
    const res = await fetch(`${API_BASE}/groups/${groupId}/note/${noteId}/permission?userId=${userId}`)
    const data = await res.json()
    return data
  },

  getNoteEditHistory: async (groupId, noteId, offset = 0, limit = 20) => {
    const res = await fetch(`${API_BASE}/groups/${groupId}/note/${noteId}/history?offset=${offset}&limit=${limit}`)
    const data = await res.json()
    if (data.success && data.data) return { list: data.data, total: data.total || 0 }
    return { list: [], total: 0 }
  }
}

export const findNoteById = async (noteId) => {
  try {
    const note = await api.getNoteById(noteId)
    if (!note) return { subject: null, note: null }
    return { subject: null, note }
  } catch (error) {
    console.error('Error finding note:', error)
    return { subject: null, note: null }
  }
}
