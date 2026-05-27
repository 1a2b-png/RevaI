<template>

  <div class="repository-detail-page">

    <div class="detail-header">

      <div>

        <div class="breadcrumb" v-if="subject">Subject / {{ subject.name }}</div>

        <h2 class="page-title">{{ note?.title || 'Note not found' }}</h2>

        <p class="note-updated" v-if="note">

          Updated at: {{ note.updatedAt }}

          <span v-if="note.isLocked" class="lock-status">🔒 Being edited by {{ note.lockedByUsername }}</span>

        </p>

      </div>

      <div class="header-actions">

        <button 

          v-if="canEdit && !isEditing" 

          class="edit-btn" 

          @click="startEditing">

          ✏️ Edit

        </button>

        <button 

          v-if="isEditing" 

          class="save-btn" 

          @click="saveNote"

          :disabled="isSaving">

          {{ isSaving ? 'Saving...' : '💾 Save' }}

        </button>

        <button 

          v-if="isEditing" 

          class="cancel-btn" 

          @click="cancelEditing">

          ✕ Cancel

        </button>

        <button class="back-btn" @click="backToList">Back to notes</button>

      </div>

    </div>



    <!-- 权限提示 -->

    <div v-if="!canView" class="permission-denied">

      <p>❌ You don't have permission to view this note.</p>

    </div>



    <!-- 查看模式 -->

    <div v-else-if="!isEditing && note" class="note-content">

      <h3 class="section-title">Note content</h3>

      <div class="note-body markdown-body" v-html="renderedContent"></div>

      

      <!-- 编辑历史按钮 -->

      <div v-if="isGroupNote" class="history-section">

        <button class="history-btn" @click="showEditHistory = !showEditHistory">

          📜 {{ showEditHistory ? 'Hide' : 'Show' }} Edit History

        </button>

        

        <div v-if="showEditHistory" class="edit-history">

          <h4>Edit History</h4>

          <div v-if="editHistory.length === 0" class="no-history">

            No edit history yet

          </div>

          <div v-else class="history-list">

            <div v-for="record in editHistory" :key="record.id" class="history-item">

              <span class="history-editor">{{ record.editorUsername }}</span>

              <span class="history-summary">{{ record.changeSummary }}</span>

              <span class="history-time">{{ formatTime(record.editTime) }}</span>

            </div>

          </div>

        </div>

      </div>

    </div>



    <!-- 编辑模式 -->

    <div v-else-if="isEditing && editingNote" class="note-edit">

      <div class="edit-container">

        <div class="edit-left">

          <div class="form-group">

            <label>Title</label>

            <input 

              v-model="editingNote.title" 

              type="text" 

              class="title-input"

              placeholder="Enter note title">

          </div>

          <div class="form-group">

            <label>Content</label>

            <textarea 

              v-model="editingNote.content" 

              class="content-input"

              placeholder="Enter note content (supports Markdown)"></textarea>

          </div>

        </div>

        

        <!-- 编辑提示 -->

        <div class="edit-info">

          <p v-if="isGroupNote" class="group-edit-notice">

            ℹ️ This is a group note. All group members will see your changes.

          </p>

          <p class="auto-save-notice">

            💡 Changes are saved automatically when you click "Save".

          </p>

        </div>

      </div>

    </div>



    <div v-else class="empty-state">

      Note not found. Please go back and select again.

    </div>

  </div>

</template>



<script setup>

import { ref, computed, onMounted, onBeforeUnmount } from 'vue'

import { useRouter } from 'vue-router'

import { marked } from 'marked'

import { api } from '../utils/api'



marked.setOptions({

  breaks: true,

  gfm: true,

})



const router = useRouter()



const props = defineProps({

  id: {

    type: [String, Number],

    required: true

  }

})



const note = ref(null)

const subject = ref(null)

const loading = ref(false)

const isEditing = ref(false)

const editingNote = ref(null)

const isSaving = ref(false)

const canView = ref(true)

const canEdit = ref(false)

const isGroupNote = ref(false)

const currentUserId = ref(null)

const showEditHistory = ref(false)

const editHistory = ref([])



const repositoryName = computed(() => note.value?.title || props.id)



const renderedContent = computed(() => {

  if (!note.value?.content) return ''

  try {

    return marked.parse(note.value.content)

  } catch (e) {

    return note.value.content.replace(/\n/g, '<br />')

  }

})



const getCurrentUserId = () => {

  const savedUser = localStorage.getItem('auth_user')

  if (savedUser) {

    try {

      const user = JSON.parse(savedUser)

      return user.id || null

    } catch (e) {

      return null

    }

  }

  return null

}



const formatTime = (timeStr) => {

  if (!timeStr) return ''

  const date = new Date(timeStr)

  return date.toLocaleString('zh-CN', { 

    year: 'numeric',

    month: '2-digit',

    day: '2-digit',

    hour: '2-digit',

    minute: '2-digit'

  })

}



const loadNote = async () => {

  loading.value = true

  currentUserId.value = getCurrentUserId()

  

  try {

    const noteData = await api.getNoteById(props.id)

    if (noteData) {

      note.value = noteData

      isGroupNote.value = !!note.value.groupId

      

      // 检查权限

      if (isGroupNote.value) {

        try {

          const res = await fetch(

            `/api/notes/${props.id}/permission?userId=${currentUserId.value}`

          )

          const data = await res.json()

          if (data.success && data.data) {

            canView.value = true

            canEdit.value = data.data.canEdit === true

            note.value = {

              ...note.value,

              isLocked: data.data.isLocked,

              lockedByUserId: data.data.lockedByUserId

            }

          }

        } catch (err) {

          console.error('Failed to check permission:', err)

        }

      } else {

        // 非群组笔记，仅创建者可编辑

        canView.value = true

        canEdit.value = note.value.userId === currentUserId.value

      }

      

      // 加载编辑历史

      if (isGroupNote.value) {

        await loadEditHistory()

      }

      

      // 加载所属科目

      if (noteData.subjectId) {

        try {

          const subjectData = await api.getSubjectById(noteData.subjectId)

          if (subjectData) {

            subject.value = subjectData

          }

        } catch (err) {

          console.error('Failed to load subject:', err)

        }

      }

    }

  } catch (error) {

    console.error('Failed to load note:', error)

    canView.value = false

  } finally {

    loading.value = false

  }

}



const loadEditHistory = async () => {

  try {

    const res = await fetch(

      `/api/notes/${props.id}/history`

    )

    const data = await res.json()

    if (data.success && data.data) {

      editHistory.value = data.data

    }

  } catch (error) {

    console.error('Failed to load edit history:', error)

  }

}



const startEditing = async () => {

  if (isGroupNote.value) {

    try {

      const res = await fetch(`/api/notes/${props.id}/lock?userId=${currentUserId.value}`, {

        method: 'POST'

      })

      const data = await res.json()

      if (!res.ok || !data.success) {

        alert(data.message || 'The note is being edited by another user')

        await loadNote()

        return

      }

      note.value = { ...note.value, isLocked: true, lockedByUserId: currentUserId.value }

    } catch (error) {

      alert('Failed to lock note: ' + (error.message || 'Unknown error'))

      return

    }

  }

  editingNote.value = {

    title: note.value.title,

    content: note.value.content

  }

  isEditing.value = true

}



const cancelEditing = async () => {

  if (isGroupNote.value && note.value?.isLocked && note.value.lockedByUserId === currentUserId.value) {

    try {

      await fetch(`/api/notes/${props.id}/unlock`, { method: 'POST' })

    } catch (error) {

      console.error('Failed to unlock note:', error)

    }

  }

  isEditing.value = false

  editingNote.value = null

  if (note.value) {

    note.value = { ...note.value, isLocked: false, lockedByUserId: null }

  }

}



const saveNote = async () => {

  if (!editingNote.value) return

  

  isSaving.value = true

  try {

    const savedUser = localStorage.getItem('auth_user')

    const editor = savedUser ? JSON.parse(savedUser) : null

    const payload = {

      title: editingNote.value.title,

      content: editingNote.value.content

    }

    const updatedNote = isGroupNote.value

      ? await api.updateNoteWithHistory(props.id, payload, currentUserId.value, editor?.username || 'Unknown')

      : await api.updateNote(props.id, payload, currentUserId.value)

    

    // 更新本地数据

    note.value = {

      ...note.value,

      ...updatedNote

    }

    

    // 重新加载编辑历史

    if (isGroupNote.value) {

      await loadEditHistory()

    }

    

    isEditing.value = false

    editingNote.value = null

    

    // 显示成功提示

    alert('Note saved successfully!')

  } catch (error) {

    console.error('Failed to save note:', error)

    alert('Failed to save note: ' + error.message)

  } finally {

    isSaving.value = false

  }

}



const backToList = () => {

  router.push('/repositories')

}



onMounted(() => {

  loadNote()

})



onBeforeUnmount(() => {

  // 如果正在编辑，取消编辑

  if (isEditing.value) {

    cancelEditing()

  }

})

</script>



<style scoped>

.repository-detail-page {

  display: flex;

  flex-direction: column;

  gap: 24px;

}



.detail-header {

  display: flex;

  justify-content: space-between;

  align-items: flex-start;

  gap: 16px;

}



.header-actions {

  display: flex;

  gap: 8px;

  flex-wrap: wrap;

  justify-content: flex-end;

}



.edit-btn, .save-btn, .cancel-btn, .back-btn, .history-btn {

  padding: 8px 16px;

  border: none;

  border-radius: 6px;

  cursor: pointer;

  font-size: 14px;

  transition: all 0.3s;

}



.edit-btn {

  background-color: #4CAF50;

  color: white;

}



.edit-btn:hover {

  background-color: #45a049;

}



.save-btn {

  background-color: #2196F3;

  color: white;

}



.save-btn:hover:not(:disabled) {

  background-color: #0b7dda;

}



.save-btn:disabled {

  opacity: 0.6;

  cursor: not-allowed;

}



.cancel-btn {

  background-color: #f44336;

  color: white;

}



.cancel-btn:hover {

  background-color: #da190b;

}



.back-btn {

  background-color: #666;

  color: white;

}



.back-btn:hover {

  background-color: #555;

}



.breadcrumb {

  font-size: 12px;

  color: #999;

  margin-bottom: 4px;

}



.page-title {

  font-size: 20px;

  font-weight: 600;

  color: #333;

  margin-bottom: 8px;

}



.note-updated {

  color: #666;

  font-size: 13px;

  display: flex;

  align-items: center;

  gap: 8px;

}



.lock-status {

  color: #f44336;

  font-weight: 600;

}



.permission-denied {

  background-color: #ffebee;

  border: 1px solid #f44336;

  border-radius: 8px;

  padding: 16px;

  color: #c62828;

  text-align: center;

  font-weight: 600;

}



.note-content {

  background-color: #fff;

  padding: 24px;

  border-radius: 12px;

  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);

}



.note-edit {

  background-color: #fff;

  padding: 24px;

  border-radius: 12px;

  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);

}



.edit-container {

  display: grid;

  grid-template-columns: 1fr 250px;

  gap: 20px;

}



@media (max-width: 1024px) {

  .edit-container {

    grid-template-columns: 1fr;

  }

}



.form-group {

  margin-bottom: 20px;

}



.form-group label {

  display: block;

  margin-bottom: 8px;

  font-weight: 600;

  color: #333;

}



.title-input {

  width: 100%;

  padding: 10px;

  border: 1px solid #ddd;

  border-radius: 6px;

  font-size: 16px;

  font-weight: 600;

}



.content-input {

  width: 100%;

  padding: 12px;

  border: 1px solid #ddd;

  border-radius: 6px;

  font-size: 14px;

  min-height: 400px;

  resize: vertical;

  font-family: 'Monaco', 'Courier New', monospace;

}



.edit-info {

  display: flex;

  flex-direction: column;

  gap: 12px;

  font-size: 13px;

}



.group-edit-notice,

.auto-save-notice {

  background-color: #e3f2fd;

  border-left: 3px solid #2196F3;

  padding: 10px;

  border-radius: 4px;

  color: #1565c0;

}



.section-title {

  font-size: 16px;

  font-weight: 600;

  margin-bottom: 12px;

}



.note-body {

  line-height: 1.8;

  color: #333;

  font-size: 15px;

  background: #fafafa;

  padding: 24px 28px;

  border-radius: 12px;

  border: 1px solid #e8e8e8;

}



.history-section {

  margin-top: 24px;

  padding-top: 24px;

  border-top: 1px solid #e8e8e8;

}



.history-btn {

  background-color: #9C27B0;

  color: white;

}



.history-btn:hover {

  background-color: #7b1fa2;

}



.edit-history {

  margin-top: 16px;

  background-color: #f5f5f5;

  border-radius: 8px;

  padding: 16px;

}



.edit-history h4 {

  margin-top: 0;

  margin-bottom: 12px;

  color: #333;

}



.no-history {

  color: #999;

  text-align: center;

  padding: 12px;

}



.history-list {

  display: flex;

  flex-direction: column;

  gap: 8px;

}



.history-item {

  display: flex;

  align-items: center;

  gap: 12px;

  padding: 8px;

  background-color: white;

  border-radius: 6px;

  font-size: 13px;

  border-left: 3px solid #2196F3;

}



.history-editor {

  font-weight: 600;

  color: #1565c0;

  min-width: 100px;

}



.history-summary {

  flex: 1;

  color: #666;

}



.history-time {

  color: #999;

  white-space: nowrap;

}



.markdown-body :deep(h1) {

  font-size: 1.8em;

  font-weight: 700;

  color: #1a1a2e;

  margin: 24px 0 16px 0;

  padding-bottom: 8px;

  border-bottom: 2px solid #1976d2;

}



.markdown-body :deep(h2) {

  font-size: 1.5em;

  font-weight: 600;

  color: #1976d2;

  margin: 20px 0 12px 0;

  padding-bottom: 6px;

  border-bottom: 1px solid #e0e0e0;

}



.markdown-body :deep(h3) {

  font-size: 1.25em;

  font-weight: 600;

  color: #333;

  margin: 16px 0 10px 0;

}



.empty-state {

  background-color: #f5f5f5;

  border-radius: 8px;

  padding: 48px 24px;

  text-align: center;

  color: #999;

}

</style>

