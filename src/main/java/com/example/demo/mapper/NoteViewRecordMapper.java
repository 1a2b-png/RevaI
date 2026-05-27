package com.example.demo.mapper;

import com.example.demo.entity.NoteViewRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface NoteViewRecordMapper {

    @Select("SELECT * FROM note_view_record WHERE user_id = #{userId} ORDER BY last_viewed_at DESC")
    List<NoteViewRecord> findByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM note_view_record WHERE user_id = #{userId} AND note_id = #{noteId}")
    NoteViewRecord findByUserIdAndNoteId(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Insert("INSERT INTO note_view_record (note_id, subject_id, user_id, note_title, view_count, first_viewed_at, last_viewed_at) " +
            "VALUES (#{noteId}, #{subjectId}, #{userId}, #{noteTitle}, #{viewCount}, #{firstViewedAt}, #{lastViewedAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(NoteViewRecord record);

    @Update("UPDATE note_view_record SET view_count = #{viewCount}, last_viewed_at = #{lastViewedAt} WHERE id = #{id}")
    int update(NoteViewRecord record);

    @Select("SELECT COUNT(*) FROM note_view_record WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(DISTINCT note_id) FROM note_view_record WHERE user_id = #{userId} AND subject_id = #{subjectId}")
    int countViewedNotesBySubjectId(@Param("userId") Long userId, @Param("subjectId") Long subjectId);
}
