package com.example.demo.service;

import java.util.List;
import java.util.Map;

import com.example.demo.entity.LearningRecord;
import com.example.demo.entity.NoteViewRecord;
import com.example.demo.entity.WeeklyLearningStats;

public interface LearningService {
    LearningRecord getOrCreateRecord(Long userId, Long noteId, Long subjectId, String noteTitle, String contentSummary);

    LearningRecord getOrCreateRecord(Long userId, Long noteId, Long subjectId, String noteTitle, String contentSummary,
            Integer pointIndex);

    LearningRecord updateReviewRecord(Long userId, Long noteId, int response);

    LearningRecord updateReviewRecord(Long userId, Long noteId, int response, Integer pointIndex);

    LearningRecord updateReviewRecordWithQuestionId(Long userId, Long noteId, String questionId, int response);

    LearningRecord updateReviewRecordById(Long userId, Long recordId, int response);
    
    List<LearningRecord> getTodayReviewItems(Long userId);

    List<LearningRecord> getTodayReviewItemsByType(Long userId, String recordType);

    List<LearningRecord> getTodayNoteReviewItems(Long userId);

    List<LearningRecord> getTodayExamWrongReviewItems(Long userId);

    LearningRecord addExamWrongQuestion(Long userId, Long noteId, Long subjectId, String noteTitle,
            String questionId, String questionTitle, String correctAnswer, String userWrongAnswer,
            String explanation, String sourceExamId);

    int getTodayReviewCount(Long userId);

    int getTodayNoteReviewCount(Long userId);

    int getTodayExamWrongReviewCount(Long userId);

    void recordNoteView(Long userId, Long noteId, Long subjectId, String noteTitle);

    NoteViewRecord getNoteViewRecord(Long userId, Long noteId);

    int getTotalViewedNotes(Long userId);

    List<WeeklyLearningStats> getWeeklyStats(Long userId, int days);

    Map<String, Object> getSubjectProgress(Long userId, Long subjectId, int totalNotes);

    Map<String, Object> getStatistics(Long userId, List<Map<String, Object>> subjects);

    int createLearningRecordsForPoints(Long userId, Long noteId, Long subjectId, String noteTitle, List<String> points);

    void createLearningRecordsForNote(Long userId, Long noteId, Long subjectId, String noteTitle, String content);

    List<LearningRecord> getSmartReviewItems(Long userId);

    List<LearningRecord> getSmartReviewItemsByType(Long userId, String recordType);

    Map<String, Object> getLearningHeatmap(Long userId, int days);

    Map<String, Object> getMultiTimeframeStats(Long userId, int days);

    Map<String, Object> getKnowledgeRadarData(Long userId);

    Map<String, Object> getReviewCalendar(Long userId, String startDate, String endDate);
}
