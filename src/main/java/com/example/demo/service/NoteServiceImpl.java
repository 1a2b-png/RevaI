package com.example.demo.service;

import com.example.demo.entity.GroupMember;
import com.example.demo.entity.Note;
import com.example.demo.entity.NoteEditHistory;
import com.example.demo.mapper.GroupMemberMapper;
import com.example.demo.mapper.NoteEditHistoryMapper;
import com.example.demo.mapper.NoteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NoteServiceImpl implements NoteService {

    @Autowired
    private NoteMapper noteMapper;

    @Autowired(required = false)
    private GroupMemberMapper groupMemberMapper;

    @Autowired(required = false)
    private NoteEditHistoryMapper noteEditHistoryMapper;

    @Autowired(required = false)
    private LearningService learningService;

    @Override
    public List<Note> getNotesBySubjectId(Long subjectId) {
        return noteMapper.findBySubjectId(subjectId);
    }

    @Override
    public Note getNoteById(Long id) {
        return noteMapper.findById(id);
    }

    @Override
    public Note createNote(Note note) {
        note.setCreateTime(LocalDateTime.now());
        note.setUpdateTime(LocalDateTime.now());
        if (note.getIsLocked() == null) {
            note.setIsLocked(false);
        }
        noteMapper.insert(note);
        Note createdNote = noteMapper.findById(note.getId());

        if (learningService != null && createdNote != null) {
            learningService.createLearningRecordsForNote(
                    createdNote.getUserId(),
                    createdNote.getId(),
                    createdNote.getSubjectId(),
                    createdNote.getTitle(),
                    createdNote.getContent());
        }

        return createdNote;
    }

    @Override
    public Note updateNote(Long id, Note note) {
        Note existingNote = noteMapper.findById(id);
        if (existingNote == null) {
            throw new RuntimeException("Note not found");
        }
        if (note.getTitle() != null) {
            existingNote.setTitle(note.getTitle());
        }
        if (note.getContent() != null) {
            existingNote.setContent(note.getContent());
        }
        if (note.getGroupId() != null) {
            existingNote.setGroupId(note.getGroupId());
        }
        existingNote.setUpdateTime(LocalDateTime.now());
        noteMapper.update(existingNote);
        return noteMapper.findById(id);
    }

    @Override
    @Transactional
    public Note updateNoteWithHistory(Long noteId, Note note, Long userId, String editorUsername) {
        Note existingNote = noteMapper.findById(noteId);
        if (existingNote == null) {
            throw new RuntimeException("Note not found");
        }

        // 记录编辑历史
        if (noteEditHistoryMapper != null) {
            NoteEditHistory history = new NoteEditHistory();
            history.setNoteId(noteId);
            history.setUserId(userId);
            history.setEditorUsername(editorUsername);
            history.setOldTitle(existingNote.getTitle());
            history.setNewTitle(note.getTitle() != null ? note.getTitle() : existingNote.getTitle());
            history.setOldContent(existingNote.getContent());
            history.setNewContent(note.getContent() != null ? note.getContent() : existingNote.getContent());
            history.setChangeSummary("Edit note");
            history.setEditTime(LocalDateTime.now());
            noteEditHistoryMapper.insert(history);
        }

        // 更新笔记并自动解锁
        if (note.getTitle() != null) {
            existingNote.setTitle(note.getTitle());
        }
        if (note.getContent() != null) {
            existingNote.setContent(note.getContent());
        }
        existingNote.setUpdateTime(LocalDateTime.now());
        existingNote.setIsLocked(false);
        existingNote.setLockedByUserId(null);
        existingNote.setLockedAt(null);

        noteMapper.update(existingNote);
        return noteMapper.findById(noteId);
    }

    @Override
    public void deleteNote(Long id) {
        noteMapper.delete(id);
    }

    @Override
    public List<Note> getNotesByGroupId(Long groupId) {
        return noteMapper.findByGroupId(groupId);
    }

    @Override
    public List<Note> getNotesBySubjectIdAndUserId(Long subjectId, Long userId) {
        return noteMapper.findBySubjectIdAndUserId(subjectId, userId);
    }

    @Override
    public boolean checkGroupNotePermission(Long noteId, Long userId) {
        Note note = noteMapper.findById(noteId);
        if (note == null || note.getGroupId() == null) {
            return true; // 非群组笔记，允许编辑
        }
        if (groupMemberMapper == null) {
            return false;
        }
        GroupMember member = groupMemberMapper.findByGroupIdAndUserId(note.getGroupId(), userId);
        if (member == null) {
            return false;
        }
        String permissionType = member.getPermissionType();
        return "edit".equals(permissionType) || "admin".equals(permissionType);
    }

    @Override
    public boolean lockNote(Long noteId, Long userId) {
        Note note = noteMapper.findById(noteId);
        if (note == null) {
            return false;
        }
        if (note.getIsLocked() != null && note.getIsLocked() &&
                !userId.equals(note.getLockedByUserId())) {
            return false; // 已被其他人锁定
        }
        noteMapper.updateLockStatus(noteId, true, userId, LocalDateTime.now());
        return true;
    }

    @Override
    public boolean unlockNote(Long noteId) {
        Note note = noteMapper.findById(noteId);
        if (note == null) {
            return false;
        }
        noteMapper.updateLockStatus(noteId, false, null, null);
        return true;
    }

    @Override
    public List<NoteEditHistory> getNoteEditHistory(Long noteId) {
        if (noteEditHistoryMapper == null) {
            return List.of();
        }
        return noteEditHistoryMapper.findByNoteIdOrderByTimeDesc(noteId);
    }
}