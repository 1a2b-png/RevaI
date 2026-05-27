package com.example.demo.service;

import com.example.demo.entity.Note;
import com.example.demo.entity.NoteEditHistory;

import java.util.List;

public interface NoteService {
    List<Note> getNotesBySubjectId(Long subjectId);
    Note getNoteById(Long id);
    Note createNote(Note note);
    Note updateNote(Long id, Note note);
    void deleteNote(Long id);
    
    // ===== 群组笔记相关 =====
    List<Note> getNotesByGroupId(Long groupId);
    List<Note> getNotesBySubjectIdAndUserId(Long subjectId, Long userId);
    Note updateNoteWithHistory(Long noteId, Note note, Long userId, String editorUsername);
    boolean checkGroupNotePermission(Long noteId, Long userId);
    boolean lockNote(Long noteId, Long userId);
    boolean unlockNote(Long noteId);
    List<NoteEditHistory> getNoteEditHistory(Long noteId);
}