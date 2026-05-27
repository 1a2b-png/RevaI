package com.example.demo.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.entity.Note;
import com.example.demo.entity.NoteEditHistory;
import com.example.demo.service.NoteService;
import com.example.demo.mapper.GroupMemberMapper;

@RestController
@RequestMapping("/api/notes")
public class NoteController {
    
    @Autowired
    private NoteService noteService;

    @Autowired(required = false)
    private GroupMemberMapper groupMemberMapper;

    // ==================== 基础 CRUD ====================

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getNoteById(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note note = noteService.getNoteById(id);
            response.put("success", true);
            response.put("data", note);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createNote(
            @RequestBody Note note,
            @RequestParam(required = false) Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (note.getGroupId() != null) {
                Long currentUserId = userId != null ? userId : note.getUserId();
                if (currentUserId == null || groupMemberMapper == null) {
                    response.put("success", false);
                    response.put("message", "User ID is required");
                    return ResponseEntity.badRequest().body(response);
                }
                com.example.demo.entity.GroupMember member = groupMemberMapper.findByGroupIdAndUserId(note.getGroupId(), currentUserId);
                String permissionType = member != null ? member.getPermissionType() : null;
                if (!"edit".equals(permissionType) && !"admin".equals(permissionType)) {
                    response.put("success", false);
                    response.put("message", "You don't have permission to create notes in this group");
                    return ResponseEntity.status(403).body(response);
                }
            }
            Note created = noteService.createNote(note);
            response.put("success", true);
            response.put("data", created);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadAndCreateNote(
            @RequestParam Long subjectId,
            @RequestParam String noteName,
            @RequestParam Long userId,
            @RequestParam(required = false) MultipartFile[] files) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note note = new Note();
            note.setTitle(noteName);
            note.setContent("AI-generated note content... (file processing and AI generation to be implemented)");
            note.setSubjectId(subjectId);
            note.setUserId(userId);
            
            Note created = noteService.createNote(note);
            response.put("success", true);
            response.put("data", created);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateNote(
            @PathVariable Long id,
            @RequestBody Note note,
            @RequestParam(required = false) Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note existingNote = noteService.getNoteById(id);
            if (existingNote == null) {
                response.put("success", false);
                response.put("message", "Note not found");
                return ResponseEntity.badRequest().body(response);
            }

            if (existingNote.getGroupId() != null && userId != null) {
                if (!noteService.checkGroupNotePermission(id, userId)) {
                    response.put("success", false);
                    response.put("message", "You don't have permission to edit this note");
                    return ResponseEntity.status(403).body(response);
                }
            }

            Note updated = noteService.updateNote(id, note);
            response.put("success", true);
            response.put("data", updated);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteNote(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note existingNote = noteService.getNoteById(id);
            if (existingNote == null) {
                response.put("success", false);
                response.put("message", "Note not found");
                return ResponseEntity.badRequest().body(response);
            }
            if (existingNote.getGroupId() != null) {
                if (userId == null || groupMemberMapper == null) {
                    response.put("success", false);
                    response.put("message", "User ID is required");
                    return ResponseEntity.badRequest().body(response);
                }
                com.example.demo.entity.GroupMember member = groupMemberMapper.findByGroupIdAndUserId(existingNote.getGroupId(), userId);
                String permissionType = member != null ? member.getPermissionType() : null;
                if (!"admin".equals(permissionType)) {
                    response.put("success", false);
                    response.put("message", "Only admin can delete group notes");
                    return ResponseEntity.status(403).body(response);
                }
            }
            noteService.deleteNote(id);
            response.put("success", true);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    // ==================== 群组笔记共享和编辑 API ====================

    @GetMapping("/group/{groupId}")
    public ResponseEntity<Map<String, Object>> getNotesByGroupId(@PathVariable Long groupId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Note> notes = noteService.getNotesByGroupId(groupId);
            response.put("success", true);
            response.put("data", notes);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/{id}/permission")
    public ResponseEntity<Map<String, Object>> checkPermission(
            @PathVariable Long id,
            @RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note note = noteService.getNoteById(id);
            if (note == null) {
                response.put("success", false);
                response.put("message", "Note not found");
                return ResponseEntity.badRequest().body(response);
            }
            boolean canEdit = noteService.checkGroupNotePermission(id, userId);
            boolean canView = true;
            boolean canManage = false;
            String permissionType = null;
            if (note.getGroupId() != null) {
                com.example.demo.entity.GroupMember member = groupMemberMapper.findByGroupIdAndUserId(note.getGroupId(), userId);
                canView = member != null;
                permissionType = member != null ? member.getPermissionType() : null;
                canManage = "admin".equals(permissionType);
            }
            
            Map<String, Object> permission = new HashMap<>();
            permission.put("canView", canView);
            permission.put("canEdit", canEdit);
            permission.put("canManage", canManage);
            permission.put("permissionType", permissionType);
            permission.put("isGroupNote", note.getGroupId() != null);
            permission.put("isLocked", note.getIsLocked());
            permission.put("lockedByUserId", note.getLockedByUserId());
            
            response.put("success", true);
            response.put("data", permission);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/{id}/lock")
    public ResponseEntity<Map<String, Object>> lockNote(
            @PathVariable Long id,
            @RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note note = noteService.getNoteById(id);
            if (note != null && note.getGroupId() != null && !noteService.checkGroupNotePermission(id, userId)) {
                response.put("success", false);
                response.put("message", "You don't have permission to edit this note");
                return ResponseEntity.status(403).body(response);
            }
            boolean locked = noteService.lockNote(id, userId);
            response.put("success", locked);
            response.put("message", locked ? "Locked successfully" : "Failed to lock. The note may already be locked by someone else");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/{id}/unlock")
    public ResponseEntity<Map<String, Object>> unlockNote(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            noteService.unlockNote(id);
            response.put("success", true);
            response.put("message", "Unlocked successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<Map<String, Object>> getEditHistory(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<NoteEditHistory> history = noteService.getNoteEditHistory(id);
            response.put("success", true);
            response.put("data", history);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PutMapping("/{id}/with-history")
    public ResponseEntity<Map<String, Object>> updateNoteWithHistory(
            @PathVariable Long id,
            @RequestBody Note note,
            @RequestParam Long userId,
            @RequestParam String editorUsername) {
        Map<String, Object> response = new HashMap<>();
        try {
            Note existingNote = noteService.getNoteById(id);
            
            // 群组笔记权限检查
            if (existingNote.getGroupId() != null) {
                if (!noteService.checkGroupNotePermission(id, userId)) {
                    response.put("success", false);
                    response.put("message", "You don't have permission to edit this note");
                    return ResponseEntity.status(403).body(response);
                }
                // 检查锁定状态
                if (existingNote.getIsLocked() != null && existingNote.getIsLocked() 
                    && !userId.equals(existingNote.getLockedByUserId())) {
                    response.put("success", false);
                    response.put("message", "This note is being edited by another user");
                    return ResponseEntity.status(423).body(response);
                }
            }

            Note updated = noteService.updateNoteWithHistory(id, note, userId, editorUsername);
            response.put("success", true);
            response.put("data", updated);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}