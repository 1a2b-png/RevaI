package com.example.demo.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

import com.example.demo.entity.Group;
import com.example.demo.entity.GroupMember;
import com.example.demo.entity.Subject;
import com.example.demo.entity.User;
import com.example.demo.mapper.GroupMemberMapper;
import com.example.demo.mapper.NoteMapper;
import com.example.demo.mapper.SubjectMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.service.GroupService;
import com.example.demo.service.NoteService;

@RestController
@RequestMapping("/api/groups")
public class GroupController {
    @Autowired
    private GroupService groupService;
    
    @Autowired
    private SubjectMapper subjectMapper;
    
    @Autowired
    private NoteMapper noteMapper;

    @Autowired
    private GroupMemberMapper groupMemberMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private NoteService noteService;
    @GetMapping
    public ResponseEntity<Map<String, Object>> getGroups(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String name) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (name != null) {
                Group group = groupService.getGroupByName(name);
                response.put("success", true);
                response.put("group", group);
                return ResponseEntity.ok(response);
            } else if (userId != null) {
                List<Group> groups = groupService.getUserGroups(userId);
                response.put("success", true);
                response.put("data", groups);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "userId or name parameter is required");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getGroupById(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = groupService.getGroupById(id);
            if (group != null && userId != null) {
                GroupMember member = groupMemberMapper.findByGroupIdAndUserId(id, userId);
                response.put("currentUserPermission", member != null ? member.getPermissionType() : null);
            }
            response.put("success", true);
            response.put("data", group);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createGroup(
            @RequestBody Map<String, Object> request,
            @RequestParam(required = false) Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = new Group();
            group.setName((String) request.get("name"));

            Long creatorId = userId;
            if (creatorId == null && request.get("creatorId") != null) {
                creatorId = Long.valueOf(request.get("creatorId").toString());
            }
            if (creatorId == null) {
                throw new RuntimeException("Creator ID is required");
            }
            group.setCreatorId(creatorId);
            
            @SuppressWarnings("unchecked")
            List<Object> memberIdsObj = (List<Object>) request.get("memberIds");
            List<Long> memberIds = null;
            if (memberIdsObj != null && !memberIdsObj.isEmpty()) {
                memberIds = memberIdsObj.stream()
                    .map(obj -> Long.valueOf(obj.toString()))
                    .toList();
            }
            
            Group created = groupService.createGroup(group, memberIds);
            response.put("success", true);
            response.put("data", created);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<Map<String, Object>> getGroupMembers(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = groupService.getGroupById(id);
            if (group == null) {
                response.put("success", false);
                response.put("message", "Group not found");
                return ResponseEntity.badRequest().body(response);
            }

            List<Map<String, Object>> members = groupMemberMapper.findByGroupId(id).stream()
                    .map(member -> {
                        Map<String, Object> item = new HashMap<>();
                        User user = userMapper.findById(member.getUserId());
                        item.put("id", member.getId());
                        item.put("userId", member.getUserId());
                        item.put("username", user != null ? user.getUsername() : "User " + member.getUserId());
                        item.put("permissionType", member.getPermissionType() != null ? member.getPermissionType() : "view");
                        item.put("isCreator", member.getUserId().equals(group.getCreatorId()));
                        item.put("joinTime", member.getJoinTime());
                        return item;
                    })
                    .toList();

            response.put("success", true);
            response.put("data", members);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/{id}/members/permissions")
    public ResponseEntity<Map<String, Object>> updateGroupMemberPermissions(
            @PathVariable Long id,
            @RequestParam Long userId,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = groupService.getGroupById(id);
            if (group == null) {
                response.put("success", false);
                response.put("message", "Group not found");
                return ResponseEntity.badRequest().body(response);
            }
            if (!userId.equals(group.getCreatorId())) {
                response.put("success", false);
                response.put("message", "Only the group owner can manage permissions");
                return ResponseEntity.status(403).body(response);
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> permissions = (List<Map<String, Object>>) request.get("permissions");
            if (permissions == null) {
                throw new RuntimeException("Permission list is required");
            }

            for (Map<String, Object> permission : permissions) {
                Long memberUserId = Long.valueOf(permission.get("userId").toString());
                String permissionType = permission.get("permissionType").toString();
                if (!List.of("view", "edit", "admin").contains(permissionType)) {
                    throw new RuntimeException("Invalid permission type: " + permissionType);
                }
                if (memberUserId.equals(group.getCreatorId())) {
                    permissionType = "admin";
                }
                groupMemberMapper.updatePermission(id, memberUserId, permissionType);
            }

            response.put("success", true);
            response.put("data", groupMemberMapper.findByGroupId(id));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/join")
    public ResponseEntity<Map<String, Object>> joinGroup(
            @RequestBody Map<String, Object> request,  
            @RequestParam(required = false) Long userId) { 
        Map<String, Object> response = new HashMap<>();
        try {
            Long groupId = Long.valueOf(request.get("groupId").toString());

            Long currentUserId = userId;
            if (currentUserId == null && request.get("userId") != null) {
                currentUserId = Long.valueOf(request.get("userId").toString());
            }
            if (currentUserId == null) {
                throw new RuntimeException("User ID is required");
            }
            
            groupService.joinGroup(groupId, currentUserId);
            response.put("success", true);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/{id}/subject")
    public ResponseEntity<Map<String, Object>> getGroupSharedSubject(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = groupService.getGroupById(id);
            if (group == null) {
                response.put("success", false);
                response.put("message", "Group not found");
                return ResponseEntity.badRequest().body(response);
            }

            String subjectName = "Group: " + group.getName();
            Subject subject = subjectMapper.findByNameAndUserId(subjectName, group.getCreatorId());
            
            if (subject != null) {
                
                subject.setNotes(noteMapper.findBySubjectId(subject.getId()));
                response.put("success", true);
                response.put("data", subject);
            } else {
                response.put("success", true);
                response.put("data", null);
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/{id}/subject")
    public ResponseEntity<Map<String, Object>> createGroupSharedSubject(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = groupService.getGroupById(id);
            if (group == null) {
                response.put("success", false);
                response.put("message", "Group not found");
                return ResponseEntity.badRequest().body(response);
            }

            String subjectName = "Group: " + group.getName();
            Subject existingSubject = subjectMapper.findByNameAndUserId(subjectName, group.getCreatorId());
            if (existingSubject != null) {
                
                existingSubject.setNotes(noteMapper.findBySubjectId(existingSubject.getId()));
                response.put("success", true);
                response.put("data", existingSubject);
                return ResponseEntity.ok(response);
            }

            Subject subject = new Subject();
            subject.setName((String) request.getOrDefault("name", subjectName));
            subject.setDescription((String) request.getOrDefault("description", "Shared workspace for group \"" + group.getName() + "\""));
            subject.setUserId(group.getCreatorId());
            subject.setVisibility("private");
            subject.setCreateTime(LocalDateTime.now());
            subject.setUpdateTime(LocalDateTime.now());
            
            subjectMapper.insert(subject);

            Subject createdSubject = subjectMapper.findById(subject.getId());
            if (createdSubject != null) {
                createdSubject.setNotes(noteMapper.findBySubjectId(createdSubject.getId()));
            }
            
            response.put("success", true);
            response.put("data", createdSubject);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 检查用户是否可以编辑群组笔记
     */
    @GetMapping("/{groupId}/note/{noteId}/permission")
    public ResponseEntity<Map<String, Object>> checkNotePermission(
            @PathVariable Long groupId,
            @PathVariable Long noteId,
            @RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            // 验证用户是否是群组成员
            Group group = groupService.getGroupById(groupId);
            if (group == null) {
                response.put("success", false);
                response.put("message", "Group not found");
                return ResponseEntity.badRequest().body(response);
            }

            GroupMember member = groupMemberMapper.findByGroupIdAndUserId(groupId, userId);
            if (member == null) {
                response.put("success", false);
                response.put("canEdit", false);
                response.put("canView", false);
                response.put("message", "You are not a member of this group");
                return ResponseEntity.status(403).body(response);
            }

            String permissionType = member.getPermissionType() != null ? member.getPermissionType() : "view";
            boolean canEdit = "edit".equals(permissionType) || "admin".equals(permissionType);
            response.put("success", true);
            response.put("canView", true);
            response.put("canEdit", canEdit);
            response.put("canManage", "admin".equals(permissionType));
            response.put("permissionType", permissionType);
            response.put("isGroupNote", true);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 获取群组笔记的编辑历史
     */
    @GetMapping("/{groupId}/note/{noteId}/history")
    public ResponseEntity<Map<String, Object>> getNoteEditHistory(
            @PathVariable Long groupId,
            @PathVariable Long noteId,
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "0") Integer offset,
            @RequestParam(required = false, defaultValue = "20") Integer limit) {
        Map<String, Object> response = new HashMap<>();
        try {
            Group group = groupService.getGroupById(groupId);
            if (group == null) {
                response.put("success", false);
                response.put("message", "Group not found");
                return ResponseEntity.badRequest().body(response);
            }

            GroupMember member = groupMemberMapper.findByGroupIdAndUserId(groupId, userId);
            if (member == null) {
                response.put("success", false);
                response.put("message", "You are not a member of this group");
                return ResponseEntity.status(403).body(response);
            }

            response.put("success", true);
            response.put("data", noteService.getNoteEditHistory(noteId));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}

