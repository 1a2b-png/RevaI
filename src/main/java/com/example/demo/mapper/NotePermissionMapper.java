package com.example.demo.mapper;

import com.example.demo.entity.NotePermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotePermissionMapper {
    int insert(NotePermission permission);
    NotePermission findByNoteIdAndGroupId(@Param("noteId") Long noteId, @Param("groupId") Long groupId);
    NotePermission findByNoteIdAndUserId(@Param("noteId") Long noteId, @Param("userId") Long userId);
    List<NotePermission> findByNoteId(@Param("noteId") Long noteId);
    int update(NotePermission permission);
    int deleteByNoteId(@Param("noteId") Long noteId);
}