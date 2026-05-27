package com.example.demo.entity;

import java.time.LocalDateTime;

/**
 * 笔记权限控制 - 控制群组成员对笔记的访问权限
 */
public class NotePermission {
    private Long id;
    private Long noteId;
    private Long groupId;      // 如果是群组笔记，可以设置群组级别的权限
    private Long userId;       // 如果设置了具体的用户，则用户级别的权限优先级更高
    private String permissionType;  // 'view' 仅查看, 'edit' 可编辑, 'admin' 管理员
    private LocalDateTime createdTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getNoteId() {
        return noteId;
    }

    public void setNoteId(Long noteId) {
        this.noteId = noteId;
    }

    public Long getGroupId() {
        return groupId;
    }

    public void setGroupId(Long groupId) {
        this.groupId = groupId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getPermissionType() {
        return permissionType;
    }

    public void setPermissionType(String permissionType) {
        this.permissionType = permissionType;
    }

    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }

    /**
     * 检查权限是否满足要求
     */
    public boolean hasPermission(String requiredPermission) {
        if ("view".equals(requiredPermission)) {
            return "view".equals(this.permissionType) || "edit".equals(this.permissionType) || "admin".equals(this.permissionType);
        } else if ("edit".equals(requiredPermission)) {
            return "edit".equals(this.permissionType) || "admin".equals(this.permissionType);
        } else if ("admin".equals(requiredPermission)) {
            return "admin".equals(this.permissionType);
        }
        return false;
    }
}
