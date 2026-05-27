package com.example.demo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.AbstractMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.demo.entity.LearningRecord;
import com.example.demo.entity.Note;
import com.example.demo.entity.NoteViewRecord;
import com.example.demo.entity.WeeklyLearningStats;
import com.example.demo.mapper.LearningRecordMapper;
import com.example.demo.mapper.NoteMapper;
import com.example.demo.mapper.NoteViewRecordMapper;
import com.example.demo.mapper.WeeklyLearningStatsMapper;

@Service
public class LearningServiceImpl implements LearningService {

    private static final BigDecimal INITIAL_EASE_FACTOR = new BigDecimal("2.50");
    private static final BigDecimal MIN_EASE_FACTOR = new BigDecimal("1.30");
    private static final BigDecimal EASY_BONUS = new BigDecimal("0.15");
    private static final BigDecimal HARD_PENALTY = new BigDecimal("0.20");

    @Autowired
    private LearningRecordMapper learningRecordMapper;

    @Autowired
    private NoteViewRecordMapper noteViewRecordMapper;

    @Autowired
    private WeeklyLearningStatsMapper weeklyLearningStatsMapper;

    @Autowired
    private NoteMapper noteMapper;

    @Autowired
    private SubjectService subjectService;

    @Override
    public LearningRecord getOrCreateRecord(Long userId, Long noteId, Long subjectId, String noteTitle,
            String contentSummary) {
        LearningRecord record = learningRecordMapper.findByUserIdAndNoteId(userId, noteId);
        if (record == null) {
            record = new LearningRecord();
            record.setNoteId(noteId);
            record.setSubjectId(subjectId);
            record.setUserId(userId);
            record.setNoteTitle(noteTitle);
            record.setContentSummary(truncateContent(contentSummary));
            record.setEaseFactor(INITIAL_EASE_FACTOR);
            record.setIntervalDays(1);
            record.setReviewCount(0);
            record.setPointIndex(0);
            record.setRecordType("note");
            record.setNextReviewDate(LocalDateTime.now().plusDays(1));
            learningRecordMapper.insert(record);
        }
        return record;
    }

    @Override
    public LearningRecord getOrCreateRecord(Long userId, Long noteId, Long subjectId, String noteTitle,
            String contentSummary, Integer pointIndex) {
        LearningRecord record = learningRecordMapper.findByUserIdAndNoteIdAndPointIndex(userId, noteId, pointIndex);
        if (record == null) {
            record = new LearningRecord();
            record.setNoteId(noteId);
            record.setSubjectId(subjectId);
            record.setUserId(userId);
            record.setNoteTitle(noteTitle);
            record.setContentSummary(truncateContent(contentSummary));
            record.setPointIndex(pointIndex);
            record.setEaseFactor(INITIAL_EASE_FACTOR);
            record.setIntervalDays(1);
            record.setReviewCount(0);
            record.setRecordType("note");
            record.setNextReviewDate(LocalDateTime.now().plusDays(1));
            learningRecordMapper.insert(record);
        }
        return record;
    }

    private String truncateContent(String content) {
        if (content == null) {
            return "";
        }
        content = content.replaceAll("<[^>]*>", "").trim();
        if (content.length() > 200) {
            return content.substring(0, 200) + "...";
        }
        return content;
    }

    @Override
    public LearningRecord updateReviewRecord(Long userId, Long noteId, int response) {
        LearningRecord record = learningRecordMapper.findByUserIdAndNoteId(userId, noteId);
        if (record == null) {
            return null;
        }

        int quality = Math.max(0, Math.min(5, response));
        BigDecimal easeFactor = record.getEaseFactor() != null ? record.getEaseFactor() : INITIAL_EASE_FACTOR;
        int interval = record.getIntervalDays() != null ? record.getIntervalDays() : 1;
        int reviewCount = record.getReviewCount() != null ? record.getReviewCount() : 0;

        if (quality >= 3) {
            if (interval == 0) {
                interval = 1;
            } else if (interval == 1) {
                interval = 6;
            } else {
                interval = Math.round(interval * easeFactor.floatValue());
            }
            easeFactor = easeFactor.add(EASY_BONUS.multiply(new BigDecimal(quality - 3)));
        } else {
            interval = 1;
            easeFactor = easeFactor.subtract(HARD_PENALTY);
        }

        if (easeFactor.compareTo(MIN_EASE_FACTOR) < 0) {
            easeFactor = MIN_EASE_FACTOR;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextReview = now.plusDays(interval);

        record.setEaseFactor(easeFactor);
        record.setIntervalDays(interval);
        record.setReviewCount(reviewCount + 1);
        record.setLastReviewDate(now);
        record.setNextReviewDate(nextReview);

        learningRecordMapper.update(record);

        updateWeeklyStats(userId, "review");

        return record;
    }

    @Override
    public LearningRecord updateReviewRecord(Long userId, Long noteId, int response, Integer pointIndex) {
        LearningRecord record = learningRecordMapper.findByUserIdAndNoteIdAndPointIndex(userId, noteId, pointIndex);
        if (record == null) {
            return null;
        }

        int quality = Math.max(0, Math.min(5, response));
        BigDecimal easeFactor = record.getEaseFactor() != null ? record.getEaseFactor() : INITIAL_EASE_FACTOR;
        int interval = record.getIntervalDays() != null ? record.getIntervalDays() : 1;
        int reviewCount = record.getReviewCount() != null ? record.getReviewCount() : 0;

        if (quality >= 3) {
            if (interval == 0) {
                interval = 1;
            } else if (interval == 1) {
                interval = 6;
            } else {
                interval = Math.round(interval * easeFactor.floatValue());
            }
            easeFactor = easeFactor.add(EASY_BONUS.multiply(new BigDecimal(quality - 3)));
        } else {
            interval = 1;
            easeFactor = easeFactor.subtract(HARD_PENALTY);
        }

        if (easeFactor.compareTo(MIN_EASE_FACTOR) < 0) {
            easeFactor = MIN_EASE_FACTOR;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextReview = now.plusDays(interval);

        record.setEaseFactor(easeFactor);
        record.setIntervalDays(interval);
        record.setReviewCount(reviewCount + 1);
        record.setLastReviewDate(now);
        record.setNextReviewDate(nextReview);

        learningRecordMapper.update(record);

        updateWeeklyStats(userId, "review");

        return record;
    }

    @Override
    public LearningRecord updateReviewRecordWithQuestionId(Long userId, Long noteId, String questionId, int response) {
        LearningRecord record = learningRecordMapper.findByUserIdAndNoteIdAndQuestionId(userId, noteId, questionId);
        if (record == null) {
            return null;
        }

        return applySm2AndSave(record, response);
    }

    /**
     * Submit an exam-wrong review by learning_record primary key (fallback when
     * the (noteId, questionId) combo can't locate a row). Returns null if the
     * record does not exist or does not belong to the given user.
     */
    public LearningRecord updateReviewRecordById(Long userId, Long recordId, int response) {
        LearningRecord record = learningRecordMapper.findById(recordId);
        if (record == null || !userId.equals(record.getUserId())) {
            return null;
        }
        return applySm2AndSave(record, response);
    }

    /**
     * Shared SM-2 logic: applies the quality rating, updates ease/interval/dates
     * and the daily weekly_learning_stats counter, then persists the record.
     */
    private LearningRecord applySm2AndSave(LearningRecord record, int response) {
        int quality = Math.max(0, Math.min(5, response));
        BigDecimal easeFactor = record.getEaseFactor() != null ? record.getEaseFactor() : INITIAL_EASE_FACTOR;
        int interval = record.getIntervalDays() != null ? record.getIntervalDays() : 1;
        int reviewCount = record.getReviewCount() != null ? record.getReviewCount() : 0;

        if (quality >= 3) {
            if (interval == 0) {
                interval = 1;
            } else if (interval == 1) {
                interval = 6;
            } else {
                interval = Math.round(interval * easeFactor.floatValue());
            }
            easeFactor = easeFactor.add(EASY_BONUS.multiply(new BigDecimal(quality - 3)));
        } else {
            interval = 1;
            easeFactor = easeFactor.subtract(HARD_PENALTY);
        }

        if (easeFactor.compareTo(MIN_EASE_FACTOR) < 0) {
            easeFactor = MIN_EASE_FACTOR;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextReview = now.plusDays(interval);

        record.setEaseFactor(easeFactor);
        record.setIntervalDays(interval);
        record.setReviewCount(reviewCount + 1);
        record.setLastReviewDate(now);
        record.setNextReviewDate(nextReview);

        learningRecordMapper.update(record);
        updateWeeklyStats(record.getUserId(), "review");

        return record;
    }

    @Override
    public List<LearningRecord> getTodayReviewItems(Long userId) {
        LocalDateTime endOfDay = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        return learningRecordMapper.findTodayReviewItemsByType(userId, endOfDay, "note");
    }

    @Override
    public List<LearningRecord> getTodayReviewItemsByType(Long userId, String recordType) {
        LocalDateTime endOfDay = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        return learningRecordMapper.findTodayReviewItemsByType(userId, endOfDay, recordType);
    }

    @Override
    public List<LearningRecord> getTodayNoteReviewItems(Long userId) {
        return getTodayReviewItemsByType(userId, "note");
    }

    @Override
    public List<LearningRecord> getTodayExamWrongReviewItems(Long userId) {
        return getTodayReviewItemsByType(userId, "exam_wrong");
    }

    @Override
    public LearningRecord addExamWrongQuestion(Long userId, Long noteId, Long subjectId, String noteTitle,
            String questionId, String questionTitle, String correctAnswer, String userWrongAnswer,
            String explanation, String sourceExamId) {
        System.out.println("开始添加错题到复习系统...");
        System.out.println("用户ID: " + userId + ", 题目ID: " + questionId + ", 笔记ID: " + noteId);

        LearningRecord existing = learningRecordMapper.findByUserIdAndNoteIdAndQuestionId(userId, noteId, questionId);
        if (existing != null) {
            System.out.println("发现已存在错题记录，更新信息...");
            // 更新现有记录
            existing.setNoteTitle(noteTitle);
            existing.setContentSummary(questionTitle);
            existing.setCorrectAnswer(correctAnswer);
            existing.setUserWrongAnswer(userWrongAnswer);
            existing.setExplanation(explanation);
            existing.setSourceExamId(sourceExamId);
            existing.setNextReviewDate(LocalDateTime.now());
            learningRecordMapper.update(existing);
            System.out.println("错题记录更新成功！");
            return existing;
        }

        LearningRecord record = new LearningRecord();
        record.setNoteId(noteId);
        record.setSubjectId(subjectId);
        record.setUserId(userId);
        record.setNoteTitle(noteTitle);
        record.setContentSummary(questionTitle);
        record.setRecordType("exam_wrong");
        record.setSourceExamId(sourceExamId);
        record.setQuestionId(questionId);
        record.setCorrectAnswer(correctAnswer);
        record.setUserWrongAnswer(userWrongAnswer);
        record.setExplanation(explanation);
        record.setEaseFactor(INITIAL_EASE_FACTOR);
        record.setIntervalDays(1);
        record.setReviewCount(0);
        // 使用负数作为point_index，避免与普通笔记复习记录冲突
        record.setPointIndex(-parseQuestionPointIndex(questionId) - 1);
        record.setNextReviewDate(LocalDateTime.now());
        learningRecordMapper.insert(record);
        System.out.println("错题添加成功！");
        return record;
    }

    private Integer parseQuestionPointIndex(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return 0;
        }

        try {
            return Math.toIntExact(Long.parseLong(questionId.trim()));
        } catch (NumberFormatException | ArithmeticException e) {
            return Math.abs(questionId.trim().hashCode());
        }
    }

    @Override
    public int getTodayReviewCount(Long userId) {
        return learningRecordMapper.countTodayReviewsByUserId(userId);
    }

    @Override
    public int getTodayNoteReviewCount(Long userId) {
        return learningRecordMapper.countTodayNoteReviewsByUserId(userId);
    }

    @Override
    public int getTodayExamWrongReviewCount(Long userId) {
        return learningRecordMapper.countTodayExamWrongReviewsByUserId(userId);
    }

    @Override
    public void recordNoteView(Long userId, Long noteId, Long subjectId, String noteTitle) {
        NoteViewRecord existing = noteViewRecordMapper.findByUserIdAndNoteId(userId, noteId);
        LocalDateTime now = LocalDateTime.now();

        Note noteFromDb = noteMapper.findById(noteId);

        if (noteFromDb == null) {
            return;
        }

        Long correctSubjectId = noteFromDb.getSubjectId();
        String correctNoteTitle = noteFromDb.getTitle();

        if (existing == null) {
            NoteViewRecord record = new NoteViewRecord();
            record.setNoteId(noteId);
            record.setSubjectId(correctSubjectId);
            record.setUserId(userId);
            record.setNoteTitle(correctNoteTitle);
            record.setViewCount(1);
            record.setFirstViewedAt(now);
            record.setLastViewedAt(now);
            noteViewRecordMapper.insert(record);

            createLearningRecordsForEachPoint(userId, noteId, correctSubjectId, correctNoteTitle,
                    noteFromDb.getContent());
        } else {
            existing.setSubjectId(correctSubjectId);
            existing.setNoteTitle(correctNoteTitle);
            existing.setViewCount(existing.getViewCount() + 1);
            existing.setLastViewedAt(now);
            noteViewRecordMapper.update(existing);
        }

        updateWeeklyStats(userId, "learning");
    }

    private void createLearningRecordsForEachPoint(Long userId, Long noteId, Long subjectId, String noteTitle,
            String content) {
        if (content == null || content.isEmpty()) {
            return;
        }

        String cleanContent = content.replaceAll("<[^>]*>", "").trim();
        List<String> points = parsePoints(cleanContent);

        if (points.isEmpty()) {
            LearningRecord record = new LearningRecord();
            record.setNoteId(noteId);
            record.setSubjectId(subjectId);
            record.setUserId(userId);
            record.setNoteTitle(noteTitle);
            record.setContentSummary(truncateContent(cleanContent));
            record.setEaseFactor(INITIAL_EASE_FACTOR);
            record.setIntervalDays(1);
            record.setReviewCount(0);
            record.setPointIndex(0);
            record.setNextReviewDate(LocalDateTime.now().plusDays(1));
            learningRecordMapper.insert(record);
        } else {
            int index = 1;
            for (String point : points) {
                LearningRecord record = new LearningRecord();
                record.setNoteId(noteId);
                record.setSubjectId(subjectId);
                record.setUserId(userId);
                record.setNoteTitle(noteTitle + " - Point " + index);
                record.setContentSummary(point.trim());
                record.setEaseFactor(INITIAL_EASE_FACTOR);
                record.setIntervalDays(1);
                record.setReviewCount(0);
                record.setPointIndex(index);
                record.setNextReviewDate(LocalDateTime.now().plusDays(1));
                learningRecordMapper.insert(record);
                index++;
            }
        }
    }

    private List<String> parsePoints(String content) {
        List<String> points = new ArrayList<>();

        String[] lines = content.split("\n");
        StringBuilder currentPoint = new StringBuilder();

        for (String line : lines) {
            line = line.trim();

            if (line.matches("^\\d+\\.?\\s+.+")) {
                if (currentPoint.length() > 0) {
                    points.add(currentPoint.toString().trim());
                    currentPoint = new StringBuilder();
                }
                currentPoint.append(line.replaceFirst("^\\d+\\.?\\s*", "").trim());
            } else if (line.matches("^[-*•●]\\s+.+")) {
                if (currentPoint.length() > 0) {
                    points.add(currentPoint.toString().trim());
                    currentPoint = new StringBuilder();
                }
                currentPoint.append(line.replaceFirst("^[-*•●]\\s*", "").trim());
            } else if (currentPoint.length() > 0) {
                currentPoint.append(" ").append(line);
            }
        }

        if (currentPoint.length() > 0) {
            points.add(currentPoint.toString().trim());
        }

        return points.stream().filter(p -> !p.isEmpty()).collect(Collectors.toList());
    }

    @Override
    public void createLearningRecordsForNote(Long userId, Long noteId, Long subjectId, String noteTitle,
            String content) {
        createLearningRecordsForEachPoint(userId, noteId, subjectId, noteTitle, content);
    }

    @Override
    public NoteViewRecord getNoteViewRecord(Long userId, Long noteId) {
        return noteViewRecordMapper.findByUserIdAndNoteId(userId, noteId);
    }

    @Override
    public int getTotalViewedNotes(Long userId) {
        return noteViewRecordMapper.countByUserId(userId);
    }

    @Override
    public List<WeeklyLearningStats> getWeeklyStats(Long userId, int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);
        List<WeeklyLearningStats> stats = weeklyLearningStatsMapper.findByUserIdAndDateRange(userId, startDate,
                endDate);

        Map<LocalDate, WeeklyLearningStats> statsMap = stats.stream()
                .collect(Collectors.toMap(WeeklyLearningStats::getStatDate, s -> s));

        List<WeeklyLearningStats> result = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate date = startDate.plusDays(i);
            WeeklyLearningStats dayStat = statsMap.get(date);
            if (dayStat == null) {
                dayStat = new WeeklyLearningStats();
                dayStat.setUserId(userId);
                dayStat.setStatDate(date);
                dayStat.setLearningCount(0);
                dayStat.setReviewCount(0);
            }
            result.add(dayStat);
        }

        return result;
    }

    @Override
    public Map<String, Object> getSubjectProgress(Long userId, Long subjectId, int totalNotes) {
        int viewedNotes = noteViewRecordMapper.countViewedNotesBySubjectId(userId, subjectId);
        int progress = totalNotes > 0 ? Math.round((float) viewedNotes / totalNotes * 100) : 0;

        Map<String, Object> result = new HashMap<>();
        result.put("subjectId", subjectId);
        result.put("totalNotes", totalNotes);
        result.put("viewedNotes", viewedNotes);
        result.put("progress", progress);

        return result;
    }

    @Override
    public Map<String, Object> getStatistics(Long userId, List<Map<String, Object>> subjects) {
        int totalViewed = getTotalViewedNotes(userId);

        // Cumulative review count: sum of review_count across all learning_record rows
        // for this user. Previously this used countByUserId(), which returns the row count
        // (so a fresh exam wrong question would already make this "1" even before any
        // review submission). Sum-of-review_count reflects the actual number of times the
        // user has reviewed something.
        List<LearningRecord> allRecords = learningRecordMapper.findByUserId(userId);
        int totalReviews = 0;
        for (LearningRecord r : allRecords) {
            if (r.getReviewCount() != null) {
                totalReviews += r.getReviewCount();
            }
        }

        List<WeeklyLearningStats> weeklyStats = getWeeklyStats(userId, 7);

        List<Map<String, Object>> subjectProgress = new ArrayList<>();
        int totalNotes = 0;
        for (Map<String, Object> subject : subjects) {
            Long subjectId = ((Number) subject.get("id")).longValue();
            List<?> notes = (List<?>) subject.get("notes");
            int noteCount = notes != null ? notes.size() : 0;

            if (noteCount == 0) {
                continue;
            }

            totalNotes += noteCount;

            Map<String, Object> progress = getSubjectProgress(userId, subjectId, noteCount);
            progress.put("subjectName", subject.get("name"));
            subjectProgress.add(progress);
        }

        int avgProgress = subjectProgress.isEmpty() ? 0
                : Math.round(subjectProgress.stream()
                        .mapToInt(s -> (Integer) s.get("progress"))
                        .sum() / (float) subjectProgress.size());

        Map<String, Object> result = new HashMap<>();
        result.put("totalNotes", totalNotes);
        result.put("viewedNotes", totalViewed);
        result.put("reviewCount", totalReviews);
        result.put("avgProgress", avgProgress);
        result.put("weeklyStats", weeklyStats);
        result.put("subjectProgress", subjectProgress);

        return result;
    }

    @Override
    public int createLearningRecordsForPoints(Long userId, Long noteId, Long subjectId, String noteTitle,
            List<String> points) {
        int count = 0;
        int index = 1;
        for (String point : points) {
            if (point == null || point.trim().isEmpty()) {
                continue;
            }
            LearningRecord record = new LearningRecord();
            record.setNoteId(noteId);
            record.setSubjectId(subjectId);
            record.setUserId(userId);
            record.setNoteTitle(noteTitle + " - Point " + index);
            record.setContentSummary(point.trim());
            record.setEaseFactor(INITIAL_EASE_FACTOR);
            record.setIntervalDays(1);
            record.setReviewCount(0);
            record.setPointIndex(index);
            record.setNextReviewDate(LocalDateTime.now().plusDays(1));
            learningRecordMapper.insert(record);
            index++;
            count++;
        }
        return count;
    }

    private void updateWeeklyStats(Long userId, String type) {
        LocalDate today = LocalDate.now();
        WeeklyLearningStats stats = weeklyLearningStatsMapper.findByUserIdAndDate(userId, today);

        if (stats == null) {
            stats = new WeeklyLearningStats();
            stats.setUserId(userId);
            stats.setStatDate(today);
            stats.setLearningCount(0);
            stats.setReviewCount(0);
            weeklyLearningStatsMapper.insert(stats);
        }

        if ("learning".equals(type)) {
            stats.setLearningCount(stats.getLearningCount() + 1);
        } else if ("review".equals(type)) {
            stats.setReviewCount(stats.getReviewCount() + 1);
        }

        weeklyLearningStatsMapper.update(stats);
    }

    @Override
    public List<LearningRecord> getSmartReviewItems(Long userId) {
        List<LearningRecord> noteItems = getTodayNoteReviewItems(userId);
        List<LearningRecord> examWrongItems = getTodayExamWrongReviewItems(userId);
        
        List<LearningRecord> allItems = new ArrayList<>();
        allItems.addAll(noteItems);
        allItems.addAll(examWrongItems);
        
        return sortBySmartPriority(allItems);
    }

    @Override
    public List<LearningRecord> getSmartReviewItemsByType(Long userId, String recordType) {
        List<LearningRecord> items = getTodayReviewItemsByType(userId, recordType);
        return sortBySmartPriority(items);
    }

    private List<LearningRecord> sortBySmartPriority(List<LearningRecord> items) {
        LocalDateTime now = LocalDateTime.now();
        
        return items.stream()
            .map(item -> {
                double priority = calculateSmartPriority(item, now);
                return new AbstractMap.SimpleEntry<>(item, priority);
            })
            .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }

    private double calculateSmartPriority(LearningRecord record, LocalDateTime now) {
        double urgencyScore = calculateUrgencyScore(record.getNextReviewDate(), now);
        double difficultyScore = calculateDifficultyScore(record.getEaseFactor());
        double streakBonus = calculateStreakBonus(record.getReviewCount());
        double recencyScore = calculateRecencyScore(record.getLastReviewDate(), now);
        
        return urgencyScore * 0.4 + difficultyScore * 0.3 + streakBonus * 0.15 + recencyScore * 0.15;
    }

    private double calculateUrgencyScore(LocalDateTime nextReviewDate, LocalDateTime now) {
        if (nextReviewDate == null) {
            return 0.5;
        }
        
        long hoursDiff = java.time.Duration.between(now, nextReviewDate).toHours();
        
        if (hoursDiff < 0) {
            double overdueHours = Math.abs(hoursDiff);
            return Math.min(1.0, 0.7 + (overdueHours / 24.0) * 0.1);
        } else if (hoursDiff < 12) {
            return 0.9;
        } else if (hoursDiff < 24) {
            return 0.7;
        } else if (hoursDiff < 48) {
            return 0.5;
        } else {
            return 0.3;
        }
    }

    private double calculateDifficultyScore(BigDecimal easeFactor) {
        if (easeFactor == null) {
            easeFactor = INITIAL_EASE_FACTOR;
        }
        
        double ef = easeFactor.doubleValue();
        
        if (ef < 1.5) {
            return 1.0;
        } else if (ef < 1.8) {
            return 0.8;
        } else if (ef < 2.2) {
            return 0.6;
        } else if (ef < 2.5) {
            return 0.4;
        } else {
            return 0.2;
        }
    }

    private double calculateStreakBonus(int reviewCount) {
        if (reviewCount >= 10) {
            return 0.3;
        } else if (reviewCount >= 5) {
            return 0.2;
        } else if (reviewCount >= 3) {
            return 0.1;
        } else {
            return 0.0;
        }
    }

    private double calculateRecencyScore(LocalDateTime lastReviewDate, LocalDateTime now) {
        if (lastReviewDate == null) {
            return 0.3;
        }
        
        long daysDiff = java.time.Duration.between(lastReviewDate, now).toDays();
        
        if (daysDiff == 0) {
            return 0.1;
        } else if (daysDiff == 1) {
            return 0.3;
        } else if (daysDiff <= 3) {
            return 0.5;
        } else if (daysDiff <= 7) {
            return 0.7;
        } else {
            return 0.9;
        }
    }

    @Override
    public Map<String, Object> getLearningHeatmap(Long userId, int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1);
        
        List<WeeklyLearningStats> statsList = weeklyLearningStatsMapper.findByUserIdAndDateRange(userId, startDate, endDate);
        
        Map<LocalDate, int[]> heatmapData = new HashMap<>();
        
        for (int i = 0; i < days; i++) {
            LocalDate date = startDate.plusDays(i);
            heatmapData.put(date, new int[]{0, 0});
        }
        
        for (WeeklyLearningStats stats : statsList) {
            if (heatmapData.containsKey(stats.getStatDate())) {
                int[] counts = heatmapData.get(stats.getStatDate());
                counts[0] = stats.getLearningCount();
                counts[1] = stats.getReviewCount();
            }
        }
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate date = startDate.plusDays(i);
            int[] counts = heatmapData.get(date);
            
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", date.toString());
            dayData.put("learningCount", counts[0]);
            dayData.put("reviewCount", counts[1]);
            dayData.put("totalCount", counts[0] + counts[1]);
            dayData.put("weekday", date.getDayOfWeek().getValue());
            dayData.put("weekNumber", date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
            
            result.add(dayData);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("data", result);
        response.put("startDate", startDate.toString());
        response.put("endDate", endDate.toString());
        response.put("totalDays", days);

        return response;
    }

    @Override
    public Map<String, Object> getMultiTimeframeStats(Long userId, int days) {
        LocalDate today = LocalDate.now();
        Map<String, Object> multiStats = new HashMap<>();

        LocalDate weekStart = today.minusDays(today.getDayOfWeek().getValue() - 1);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate quarterStart = today.withMonth(((today.getMonthValue() - 1) / 3) * 3 + 1).withDayOfMonth(1);

        LocalDate prevWeekStart = weekStart.minusWeeks(1);
        LocalDate prevMonthStart = monthStart.minusMonths(1);
        LocalDate prevQuarterStart = quarterStart.minusMonths(3);

        WeeklyLearningStats currentWeek = getAggregatedStats(userId, weekStart, today);
        WeeklyLearningStats prevWeek = getAggregatedStats(userId, prevWeekStart, weekStart.minusDays(1));
        WeeklyLearningStats currentMonth = getAggregatedStats(userId, monthStart, today);
        WeeklyLearningStats prevMonth = getAggregatedStats(userId, prevMonthStart, monthStart.minusDays(1));
        WeeklyLearningStats currentQuarter = getAggregatedStats(userId, quarterStart, today);
        WeeklyLearningStats prevQuarter = getAggregatedStats(userId, prevQuarterStart, quarterStart.minusDays(1));
        WeeklyLearningStats lastNDays = getAggregatedStats(userId, today.minusDays(days), today);

        Map<String, Object> weekData = new HashMap<>();
        weekData.put("current", currentWeek);
        weekData.put("previous", prevWeek);
        weekData.put("change", calculateChange(currentWeek, prevWeek));
        weekData.put("changePercent", calculateChangePercent(currentWeek, prevWeek));

        Map<String, Object> monthData = new HashMap<>();
        monthData.put("current", currentMonth);
        monthData.put("previous", prevMonth);
        monthData.put("change", calculateChange(currentMonth, prevMonth));
        monthData.put("changePercent", calculateChangePercent(currentMonth, prevMonth));

        Map<String, Object> quarterData = new HashMap<>();
        quarterData.put("current", currentQuarter);
        quarterData.put("previous", prevQuarter);
        quarterData.put("change", calculateChange(currentQuarter, prevQuarter));
        quarterData.put("changePercent", calculateChangePercent(currentQuarter, prevQuarter));

        Map<String, Object> totalData = new HashMap<>();
        totalData.put("period", days + "天");
        totalData.put("stats", lastNDays);
        totalData.put("dailyAvg", days > 0 ? lastNDays.getLearningCount() / days : 0);

        multiStats.put("week", weekData);
        multiStats.put("month", monthData);
        multiStats.put("quarter", quarterData);
        multiStats.put("total", totalData);
        multiStats.put("generatedAt", LocalDateTime.now().toString());

        return multiStats;
    }

    private WeeklyLearningStats getAggregatedStats(Long userId, LocalDate startDate, LocalDate endDate) {
        List<WeeklyLearningStats> statsList = weeklyLearningStatsMapper.findByUserIdAndDateRange(userId, startDate, endDate);

        WeeklyLearningStats aggregated = new WeeklyLearningStats();
        aggregated.setUserId(userId);

        int totalLearning = 0;
        int totalReview = 0;

        for (WeeklyLearningStats stats : statsList) {
            totalLearning += stats.getLearningCount();
            totalReview += stats.getReviewCount();
        }

        aggregated.setLearningCount(totalLearning);
        aggregated.setReviewCount(totalReview);
        aggregated.setStatDate(endDate);

        return aggregated;
    }

    private int calculateChange(WeeklyLearningStats current, WeeklyLearningStats previous) {
        if (previous == null || previous.getLearningCount() == 0) {
            return current.getLearningCount();
        }
        return current.getLearningCount() - previous.getLearningCount();
    }

    private double calculateChangePercent(WeeklyLearningStats current, WeeklyLearningStats previous) {
        if (previous == null || previous.getLearningCount() == 0) {
            return current.getLearningCount() > 0 ? 100.0 : 0.0;
        }
        return ((double) (current.getLearningCount() - previous.getLearningCount()) / previous.getLearningCount()) * 100;
    }

    @Override
    public Map<String, Object> getKnowledgeRadarData(Long userId) {
        List<LearningRecord> records = learningRecordMapper.findByUserId(userId);
        
        Map<Long, SubjectKnowledgeStats> subjectStatsMap = new HashMap<>();
        
        for (LearningRecord record : records) {
            Long subjectId = record.getSubjectId();
            if (subjectId == null) continue;
            
            subjectStatsMap.computeIfAbsent(subjectId, k -> new SubjectKnowledgeStats())
                .addRecord(record);
        }
        
        List<Map<String, Object>> radarData = new ArrayList<>();
        int maxReviewCount = 0;
        double maxEaseFactor = 0;
        
        for (Map.Entry<Long, SubjectKnowledgeStats> entry : subjectStatsMap.entrySet()) {
            Long subjectId = entry.getKey();
            SubjectKnowledgeStats stats = entry.getValue();
            
            String subjectName = subjectService.getSubjectName(subjectId);
            
            double masteryScore = calculateMasteryScore(stats);
            
            Map<String, Object> subjectData = new HashMap<>();
            subjectData.put("subjectId", subjectId);
            subjectData.put("subjectName", subjectName != null ? subjectName : "Unknown");
            subjectData.put("reviewCount", stats.getReviewCount());
            subjectData.put("avgEaseFactor", stats.getAvgEaseFactor());
            subjectData.put("masteryScore", masteryScore);
            subjectData.put("lastReviewDate", stats.getLastReviewDate() != null ? stats.getLastReviewDate().toString() : null);
            subjectData.put("totalRecords", stats.getTotalRecords());
            
            radarData.add(subjectData);
            
            if (stats.getReviewCount() > maxReviewCount) maxReviewCount = stats.getReviewCount();
            if (stats.getAvgEaseFactor() > maxEaseFactor) maxEaseFactor = stats.getAvgEaseFactor();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("data", radarData);
        result.put("maxReviewCount", maxReviewCount);
        result.put("maxEaseFactor", maxEaseFactor);
        result.put("subjectCount", radarData.size());
        
        return result;
    }

    private double calculateMasteryScore(SubjectKnowledgeStats stats) {
        double reviewScore = stats.getReviewCount() > 0 ? Math.min(stats.getReviewCount() * 10, 100) : 0;
        double easeFactorScore = stats.getAvgEaseFactor() > 0 ? (stats.getAvgEaseFactor() - 1.3) * 50 : 0;
        return Math.min((reviewScore + easeFactorScore) / 2, 100);
    }

    private static class SubjectKnowledgeStats {
        private int reviewCount = 0;
        private double totalEaseFactor = 0;
        private int easeFactorCount = 0;
        private LocalDateTime lastReviewDate;
        private int totalRecords = 0;
        
        public void addRecord(LearningRecord record) {
            if (record.getReviewCount() != null) {
                reviewCount += record.getReviewCount();
            }
            if (record.getEaseFactor() != null && record.getEaseFactor().compareTo(BigDecimal.ZERO) > 0) {
                totalEaseFactor += record.getEaseFactor().doubleValue();
                easeFactorCount++;
            }
            if (record.getLastReviewDate() != null) {
                if (lastReviewDate == null || record.getLastReviewDate().isAfter(lastReviewDate)) {
                    lastReviewDate = record.getLastReviewDate();
                }
            }
            totalRecords++;
        }
        
        public int getReviewCount() { return reviewCount; }
        public double getAvgEaseFactor() { return easeFactorCount > 0 ? totalEaseFactor / easeFactorCount : 0; }
        public LocalDateTime getLastReviewDate() { return lastReviewDate; }
        public int getTotalRecords() { return totalRecords; }
    }

    @Override
    public Map<String, Object> getReviewCalendar(Long userId, String startDate, String endDate) {
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        
        List<LearningRecord> records = learningRecordMapper.findByUserId(userId);
        
        Map<LocalDate, List<Map<String, Object>>> calendarData = new TreeMap<>();
        
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            calendarData.put(date, new ArrayList<>());
        }
        
        for (LearningRecord record : records) {
            if (record.getLastReviewDate() != null) {
                LocalDate reviewDate = record.getLastReviewDate().toLocalDate();
                if (!reviewDate.isBefore(start) && !reviewDate.isAfter(end)) {
                    Map<String, Object> recordData = new HashMap<>();
                    recordData.put("id", record.getId());
                    recordData.put("noteId", record.getNoteId());
                    recordData.put("noteTitle", record.getNoteTitle());
                    recordData.put("subjectId", record.getSubjectId());
                    recordData.put("subjectName", subjectService.getSubjectName(record.getSubjectId()));
                    recordData.put("reviewCount", record.getReviewCount());
                    recordData.put("easeFactor", record.getEaseFactor());
                    recordData.put("reviewDate", record.getLastReviewDate().toString());
                    recordData.put("recordType", record.getRecordType());
                    
                    calendarData.get(reviewDate).add(recordData);
                }
            }
        }
        
        List<Map<String, Object>> resultList = new ArrayList<>();
        int totalReviewCount = 0;
        
        for (Map.Entry<LocalDate, List<Map<String, Object>>> entry : calendarData.entrySet()) {
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", entry.getKey().toString());
            dayData.put("records", entry.getValue());
            dayData.put("dayReviewCount", entry.getValue().size());
            dayData.put("isToday", entry.getKey().equals(LocalDate.now()));
            
            resultList.add(dayData);
            totalReviewCount += entry.getValue().size();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("data", resultList);
        result.put("startDate", startDate);
        result.put("endDate", endDate);
        result.put("totalReviewCount", totalReviewCount);
        result.put("activeDays", (int) calendarData.values().stream().filter(list -> !list.isEmpty()).count());
        
        return result;
    }
}