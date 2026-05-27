package com.example.demo.mapper;

import com.example.demo.entity.Note;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.time.LocalDateTime;

@Mapper
public interface NoteMapper {
    List<Note> findBySubjectId(Long subjectId);
    Note findById(Long id);
    int insert(Note note);
    int update(Note note);
    int delete(Long id);
    int deleteBySubjectId(Long subjectId);
    
    // ===== 群组笔记相关方法 =====
    List<Note> findByGroupId(Long groupId);
    List<Note> findBySubjectIdAndUserId(@Param("subjectId") Long subjectId, @Param("userId") Long userId);
    int updateLockStatus(@Param("id") Long id, @Param("isLocked") Boolean isLocked, 
                         @Param("lockedByUserId") Long lockedByUserId, @Param("lockedAt") LocalDateTime lockedAt);
}