package com.example.demo.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Exam;
import com.example.demo.entity.LearningRecord;
import com.example.demo.entity.WeeklyLearningStats;
import com.example.demo.mapper.ExamMapper;
import com.example.demo.service.LearningService;
import com.example.demo.service.SubjectService;

@RestController
@RequestMapping("/api/learning")
@CrossOrigin(origins = "*")
public class LearningController {

    @Autowired
    private LearningService learningService;

    @Autowired
    private SubjectService subjectService;

    @Autowired
    private ExamMapper examMapper;

    @GetMapping("/review/notes")
    public Map<String, Object> getTodayNoteReviewItems(@RequestParam Long userId) {
        List<LearningRecord> items = learningService.getTodayNoteReviewItems(userId);

        List<Map<String, Object>> itemsWithSubject = items.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("noteId", item.getNoteId());
            map.put("subjectId", item.getSubjectId());
            map.put("subjectName", subjectService.getSubjectName(item.getSubjectId()));
            map.put("userId", item.getUserId());
            map.put("noteTitle", item.getNoteTitle());
            map.put("contentSummary", item.getContentSummary());
            map.put("easeFactor", item.getEaseFactor());
            map.put("intervalDays", item.getIntervalDays());
            map.put("reviewCount", item.getReviewCount());
            map.put("lastReviewDate", item.getLastReviewDate());
            map.put("nextReviewDate", item.getNextReviewDate());
            map.put("pointIndex", item.getPointIndex());
            map.put("recordType", item.getRecordType());
            return map;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", itemsWithSubject);
        result.put("totalCount", itemsWithSubject.size());
        return result;
    }

    @GetMapping("/review/exam-wrongs")
    public Map<String, Object> getTodayExamWrongReviewItems(@RequestParam Long userId) {
        List<LearningRecord> items = learningService.getTodayExamWrongReviewItems(userId);

        List<Map<String, Object>> itemsWithSubject = items.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("noteId", item.getNoteId());
            map.put("subjectId", item.getSubjectId());
            map.put("subjectName", subjectService.getSubjectName(item.getSubjectId()));
            map.put("userId", item.getUserId());
            map.put("noteTitle", item.getNoteTitle());
            map.put("contentSummary", item.getContentSummary());
            map.put("questionId", item.getQuestionId());
            map.put("correctAnswer", item.getCorrectAnswer());
            map.put("userWrongAnswer", item.getUserWrongAnswer());
            map.put("explanation", item.getExplanation());
            map.put("sourceExamId", item.getSourceExamId());
            // 获取考试名称
            String examName = "Unknown";
            if (item.getSourceExamId() != null && !item.getSourceExamId().isEmpty()) {
                try {
                    Long examId = Long.parseLong(item.getSourceExamId());
                    Exam exam = examMapper.findById(examId);
                    if (exam != null && exam.getTitle() != null && !exam.getTitle().isEmpty()) {
                        examName = exam.getTitle();
                    }
                } catch (NumberFormatException e) {
                    examName = "Exam #" + item.getSourceExamId();
                }
            }
            map.put("sourceExamName", examName);
            map.put("easeFactor", item.getEaseFactor());
            map.put("intervalDays", item.getIntervalDays());
            map.put("reviewCount", item.getReviewCount());
            map.put("lastReviewDate", item.getLastReviewDate());
            map.put("nextReviewDate", item.getNextReviewDate());
            map.put("recordType", item.getRecordType());
            return map;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", itemsWithSubject);
        result.put("totalCount", itemsWithSubject.size());
        return result;
    }

    @PostMapping("/review/exam-wrong")
    public Map<String, Object> addExamWrongQuestion(
            @RequestParam Long userId,
            @RequestParam Long noteId,
            @RequestParam Long subjectId,
            @RequestParam String noteTitle,
            @RequestParam String questionId,
            @RequestParam String questionTitle,
            @RequestParam String correctAnswer,
            @RequestParam(required = false) String userWrongAnswer,
            @RequestParam(required = false) String explanation,
            @RequestParam(required = false) String sourceExamId) {

        LearningRecord record = learningService.addExamWrongQuestion(
                userId, noteId, subjectId, noteTitle,
                questionId, questionTitle, correctAnswer, userWrongAnswer, explanation, sourceExamId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", record);
        return result;
    }

    @PostMapping("/review/exam-wrong/submit")
    public Map<String, Object> submitExamWrongReview(
            @RequestParam Long userId,
            @RequestParam(required = false) Long noteId,
            @RequestParam(required = false) String questionId,
            @RequestParam(required = false) Long recordId,
            @RequestParam int response) {

        Map<String, Object> result = new HashMap<>();
        try {
            LearningRecord record = null;

            // Preferred path: look up by (userId, noteId, questionId).
            if (noteId != null && questionId != null && !questionId.isEmpty()) {
                record = learningService.updateReviewRecordWithQuestionId(userId, noteId, questionId, response);
            }

            // Fallback: if the (noteId, questionId) lookup didn't find a row,
            // try the learning_record primary key.
            if (record == null && recordId != null) {
                record = learningService.updateReviewRecordById(userId, recordId, response);
            }

            if (record == null) {
                result.put("success", false);
                result.put("message", "Wrong-question review record not found "
                        + "(userId=" + userId + ", noteId=" + noteId
                        + ", questionId=" + questionId + ", recordId=" + recordId + ")");
                return result;
            }

            result.put("success", true);
            result.put("data", record);
            return result;
        } catch (Exception e) {
            // Surface backend errors instead of letting the front-end see only
            // a generic "Failed to submit wrong question review".
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "Failed to submit exam-wrong review: " + e.getClass().getSimpleName()
                    + " - " + e.getMessage());
            return result;
        }
    }

    @GetMapping("/review/today")
    public Map<String, Object> getTodayReviewItems(@RequestParam Long userId) {
        List<LearningRecord> noteItems = learningService.getTodayNoteReviewItems(userId);
        List<LearningRecord> examItems = learningService.getTodayExamWrongReviewItems(userId);
        int completedToday = learningService.getTodayReviewCount(userId);

        List<Map<String, Object>> noteItemsWithSubject = noteItems.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("noteId", item.getNoteId());
            map.put("subjectId", item.getSubjectId());
            map.put("subjectName", subjectService.getSubjectName(item.getSubjectId()));
            map.put("userId", item.getUserId());
            map.put("noteTitle", item.getNoteTitle());
            map.put("contentSummary", item.getContentSummary());
            map.put("easeFactor", item.getEaseFactor());
            map.put("intervalDays", item.getIntervalDays());
            map.put("reviewCount", item.getReviewCount());
            map.put("lastReviewDate", item.getLastReviewDate());
            map.put("nextReviewDate", item.getNextReviewDate());
            map.put("pointIndex", item.getPointIndex());
            map.put("recordType", "note");
            return map;
        }).toList();

        List<Map<String, Object>> examItemsWithSubject = examItems.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("noteId", item.getNoteId());
            map.put("subjectId", item.getSubjectId());
            map.put("subjectName", subjectService.getSubjectName(item.getSubjectId()));
            map.put("userId", item.getUserId());
            map.put("noteTitle", item.getNoteTitle());
            map.put("contentSummary", item.getContentSummary());
            map.put("questionId", item.getQuestionId());
            map.put("correctAnswer", item.getCorrectAnswer());
            map.put("userWrongAnswer", item.getUserWrongAnswer());
            map.put("explanation", item.getExplanation());
            map.put("sourceExamId", item.getSourceExamId());
            // 获取考试名称
            String examName = "Unknown";
            if (item.getSourceExamId() != null && !item.getSourceExamId().isEmpty()) {
                try {
                    Long examId = Long.parseLong(item.getSourceExamId());
                    Exam exam = examMapper.findById(examId);
                    if (exam != null && exam.getTitle() != null && !exam.getTitle().isEmpty()) {
                        examName = exam.getTitle();
                    }
                } catch (NumberFormatException e) {
                    examName = "Exam #" + item.getSourceExamId();
                }
            }
            map.put("sourceExamName", examName);
            map.put("easeFactor", item.getEaseFactor());
            map.put("intervalDays", item.getIntervalDays());
            map.put("reviewCount", item.getReviewCount());
            map.put("lastReviewDate", item.getLastReviewDate());
            map.put("nextReviewDate", item.getNextReviewDate());
            map.put("recordType", "exam_wrong");
            return map;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("noteItems", noteItemsWithSubject);
        result.put("examWrongItems", examItemsWithSubject);
        result.put("completedToday", completedToday);
        result.put("totalCount", noteItemsWithSubject.size() + examItemsWithSubject.size());
        // 添加详细统计信息
        result.put("noteReviewCount", noteItemsWithSubject.size());
        result.put("examWrongReviewCount", examItemsWithSubject.size());
        result.put("noteCompletedToday", learningService.getTodayNoteReviewCount(userId));
        result.put("examWrongCompletedToday", learningService.getTodayExamWrongReviewCount(userId));
        return result;
    }

    @PostMapping("/review")
    public Map<String, Object> submitReview(
            @RequestParam Long userId,
            @RequestParam Long noteId,
            @RequestParam Long subjectId,
            @RequestParam String noteTitle,
            @RequestParam(required = false) String contentSummary,
            @RequestParam int response,
            @RequestParam(defaultValue = "0") Integer pointIndex) {

        Map<String, Object> result = new HashMap<>();
        try {
            LearningRecord record = learningService.getOrCreateRecord(userId, noteId, subjectId, noteTitle, contentSummary, pointIndex);
            LearningRecord updated = learningService.updateReviewRecord(userId, noteId, response, pointIndex);

            result.put("success", true);
            result.put("data", updated != null ? updated : record);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "Failed to submit review: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            return result;
        }
    }

    @PostMapping("/view")
    public Map<String, Object> recordNoteView(
            @RequestParam Long userId,
            @RequestParam Long noteId,
            @RequestParam Long subjectId,
            @RequestParam String noteTitle) {

        learningService.recordNoteView(userId, noteId, subjectId, noteTitle);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    @GetMapping("/stats/weekly")
    public Map<String, Object> getWeeklyStats(@RequestParam Long userId, @RequestParam(defaultValue = "7") int days) {
        List<WeeklyLearningStats> stats = learningService.getWeeklyStats(userId, days);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", stats);
        return result;
    }

    @GetMapping("/stats/overview")
    public Map<String, Object> getStatistics(@RequestParam Long userId) {
        List<Map<String, Object>> subjects = subjectService.getAllSubjectsWithNotes(userId);
        Map<String, Object> stats = learningService.getStatistics(userId, subjects);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", stats);
        return result;
    }

    @GetMapping("/progress/{subjectId}")
    public Map<String, Object> getSubjectProgress(
            @PathVariable Long subjectId,
            @RequestParam Long userId,
            @RequestParam int totalNotes) {

        Map<String, Object> progress = learningService.getSubjectProgress(userId, subjectId, totalNotes);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", progress);
        return result;
    }
    
    @PostMapping("/records/batch")
    public Map<String, Object> createBatchLearningRecords(
            @RequestParam Long userId,
            @RequestParam Long noteId,
            @RequestParam Long subjectId,
            @RequestParam String noteTitle,
            @RequestBody List<String> points) {
        
        int created = learningService.createLearningRecordsForPoints(userId, noteId, subjectId, noteTitle, points);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("created", created);
        return result;
    }

    @GetMapping("/review/smart")
    public Map<String, Object> getSmartReviewItems(@RequestParam Long userId) {
        List<LearningRecord> items = learningService.getSmartReviewItems(userId);

        List<Map<String, Object>> itemsWithSubject = items.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("noteId", item.getNoteId());
            map.put("subjectId", item.getSubjectId());
            map.put("subjectName", subjectService.getSubjectName(item.getSubjectId()));
            map.put("userId", item.getUserId());
            map.put("noteTitle", item.getNoteTitle());
            map.put("contentSummary", item.getContentSummary());
            map.put("questionId", item.getQuestionId());
            map.put("correctAnswer", item.getCorrectAnswer());
            map.put("userWrongAnswer", item.getUserWrongAnswer());
            map.put("explanation", item.getExplanation());
            map.put("sourceExamId", item.getSourceExamId());
            map.put("sourceExamName", getExamName(item.getSourceExamId()));
            map.put("easeFactor", item.getEaseFactor());
            map.put("intervalDays", item.getIntervalDays());
            map.put("reviewCount", item.getReviewCount());
            map.put("lastReviewDate", item.getLastReviewDate());
            map.put("nextReviewDate", item.getNextReviewDate());
            map.put("pointIndex", item.getPointIndex());
            map.put("recordType", item.getRecordType());
            return map;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", itemsWithSubject);
        result.put("totalCount", itemsWithSubject.size());
        return result;
    }

    @GetMapping("/review/smart/{type}")
    public Map<String, Object> getSmartReviewItemsByType(
            @PathVariable String type,
            @RequestParam Long userId) {
        List<LearningRecord> items = learningService.getSmartReviewItemsByType(userId, type);

        List<Map<String, Object>> itemsWithSubject = items.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("noteId", item.getNoteId());
            map.put("subjectId", item.getSubjectId());
            map.put("subjectName", subjectService.getSubjectName(item.getSubjectId()));
            map.put("userId", item.getUserId());
            map.put("noteTitle", item.getNoteTitle());
            map.put("contentSummary", item.getContentSummary());
            map.put("questionId", item.getQuestionId());
            map.put("correctAnswer", item.getCorrectAnswer());
            map.put("userWrongAnswer", item.getUserWrongAnswer());
            map.put("explanation", item.getExplanation());
            map.put("sourceExamId", item.getSourceExamId());
            map.put("sourceExamName", getExamName(item.getSourceExamId()));
            map.put("easeFactor", item.getEaseFactor());
            map.put("intervalDays", item.getIntervalDays());
            map.put("reviewCount", item.getReviewCount());
            map.put("lastReviewDate", item.getLastReviewDate());
            map.put("nextReviewDate", item.getNextReviewDate());
            map.put("pointIndex", item.getPointIndex());
            map.put("recordType", item.getRecordType());
            return map;
        }).toList();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", itemsWithSubject);
        result.put("totalCount", itemsWithSubject.size());
        return result;
    }

    @GetMapping("/stats/heatmap")
    public Map<String, Object> getLearningHeatmap(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "90") int days) {
        Map<String, Object> heatmap = learningService.getLearningHeatmap(userId, days);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", heatmap);
        return result;
    }

    @GetMapping("/stats/multi-timeframe")
    public Map<String, Object> getMultiTimeframeStats(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "30") int days) {
        Map<String, Object> stats = learningService.getMultiTimeframeStats(userId, days);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", stats);
        return result;
    }

    @GetMapping("/stats/knowledge-radar")
    public Map<String, Object> getKnowledgeRadarData(@RequestParam Long userId) {
        Map<String, Object> radarData = learningService.getKnowledgeRadarData(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", radarData);
        return result;
    }

    @GetMapping("/stats/review-calendar")
    public Map<String, Object> getReviewCalendar(
            @RequestParam Long userId,
            @RequestParam String startDate,
            @RequestParam String endDate) {
        Map<String, Object> calendarData = learningService.getReviewCalendar(userId, startDate, endDate);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", calendarData);
        return result;
    }

    private String getExamName(String sourceExamId) {
        if (sourceExamId == null || sourceExamId.isEmpty()) {
            return "Unknown";
        }
        try {
            Long examId = Long.parseLong(sourceExamId);
            Exam exam = examMapper.findById(examId);
            if (exam != null && exam.getTitle() != null && !exam.getTitle().isEmpty()) {
                return exam.getTitle();
            }
        } catch (NumberFormatException e) {
            return "Exam #" + sourceExamId;
        }
        return "Unknown";
    }
}