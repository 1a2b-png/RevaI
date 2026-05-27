package com.example.demo.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.example.demo.entity.LearningRecord;

@Mapper
public interface LearningRecordMapper {

        @Select("SELECT * FROM learning_record WHERE user_id = #{userId} ORDER BY next_review_date ASC")
        List<LearningRecord> findByUserId(@Param("userId") Long userId);

        @Select("SELECT * FROM learning_record WHERE user_id = #{userId} AND next_review_date <= #{date} AND record_type = #{recordType} ORDER BY next_review_date ASC")
        List<LearningRecord> findTodayReviewItemsByType(@Param("userId") Long userId, @Param("date") LocalDateTime date, @Param("recordType") String recordType);

        @Select("SELECT * FROM learning_record WHERE user_id = #{userId} AND note_id = #{noteId} AND question_id = #{questionId}")
        LearningRecord findByUserIdAndNoteIdAndQuestionId(@Param("userId") Long userId, @Param("noteId") Long noteId, @Param("questionId") String questionId);

        @Select("SELECT * FROM learning_record WHERE user_id = #{userId} AND note_id = #{noteId} AND point_index = 0")
        LearningRecord findByUserIdAndNoteId(@Param("userId") Long userId, @Param("noteId") Long noteId);

        @Select("SELECT * FROM learning_record WHERE user_id = #{userId} AND note_id = #{noteId} AND point_index = #{pointIndex}")
        LearningRecord findByUserIdAndNoteIdAndPointIndex(@Param("userId") Long userId, @Param("noteId") Long noteId, @Param("pointIndex") Integer pointIndex);

        @Insert("INSERT INTO learning_record (note_id, subject_id, user_id, note_title, content_summary, ease_factor, interval_days, review_count, last_review_date, next_review_date, point_index, record_type, source_exam_id, question_id, correct_answer, user_wrong_answer, explanation) "
                        +
                        "VALUES (#{noteId}, #{subjectId}, #{userId}, #{noteTitle}, #{contentSummary}, #{easeFactor}, #{intervalDays}, #{reviewCount}, #{lastReviewDate}, #{nextReviewDate}, #{pointIndex}, #{recordType}, #{sourceExamId}, #{questionId}, #{correctAnswer}, #{userWrongAnswer}, #{explanation})")
        @Options(useGeneratedKeys = true, keyProperty = "id")
        int insert(LearningRecord record);

        @Update("UPDATE learning_record SET note_title = #{noteTitle}, content_summary = #{contentSummary}, ease_factor = #{easeFactor}, "
                        +
                        "interval_days = #{intervalDays}, review_count = #{reviewCount}, last_review_date = #{lastReviewDate}, next_review_date = #{nextReviewDate}, "
                        +
                        "record_type = #{recordType}, source_exam_id = #{sourceExamId}, question_id = #{questionId}, correct_answer = #{correctAnswer}, user_wrong_answer = #{userWrongAnswer}, explanation = #{explanation}, "
                        +
                        "update_time = CURRENT_TIMESTAMP WHERE id = #{id}")
        int update(LearningRecord record);

        @Select("SELECT * FROM learning_record WHERE id = #{id}")
        LearningRecord findById(@Param("id") Long id);

        @Select("SELECT COUNT(*) FROM learning_record WHERE user_id = #{userId}")
        int countByUserId(@Param("userId") Long userId);

        @Select("SELECT COUNT(*) FROM learning_record WHERE user_id = #{userId} AND DATE(last_review_date) = CURDATE()")
        int countTodayReviewsByUserId(@Param("userId") Long userId);

        @Select("SELECT COUNT(*) FROM learning_record WHERE user_id = #{userId} AND DATE(last_review_date) = CURDATE() AND record_type = 'note'")
        int countTodayNoteReviewsByUserId(@Param("userId") Long userId);

        @Select("SELECT COUNT(*) FROM learning_record WHERE user_id = #{userId} AND DATE(last_review_date) = CURDATE() AND record_type = 'exam_wrong'")
        int countTodayExamWrongReviewsByUserId(@Param("userId") Long userId);
}