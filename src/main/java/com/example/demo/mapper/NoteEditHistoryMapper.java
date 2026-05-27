package com.example.demo.mapper;

import com.example.demo.entity.NoteEditHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NoteEditHistoryMapper {
    int insert(NoteEditHistory history);
    List<NoteEditHistory> findByNoteId(@Param("noteId") Long noteId);
    List<NoteEditHistory> findByNoteIdOrderByTimeDesc(@Param("noteId") Long noteId);
}
