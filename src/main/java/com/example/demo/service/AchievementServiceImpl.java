package com.example.demo.service;

import com.example.demo.entity.Achievement;
import com.example.demo.entity.DailyStreak;
import com.example.demo.mapper.AchievementMapper;
import com.example.demo.mapper.DailyStreakMapper;
import com.example.demo.mapper.LearningRecordMapper;
import com.example.demo.mapper.SubjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AchievementServiceImpl implements AchievementService {

    @Autowired
    private AchievementMapper achievementMapper;

    @Autowired
    private DailyStreakMapper dailyStreakMapper;

    @Autowired
    private LearningRecordMapper learningRecordMapper;

    @Autowired
    private SubjectMapper subjectMapper;

    private static final Map<String, Achievement> DEFAULT_ACHIEVEMENTS = new HashMap<>();

    static {
        DEFAULT_ACHIEVEMENTS.put("FIRST_NOTE", new Achievement("FIRST_NOTE", "First Note",
                "Create your first note", "📝", "learning", "NOTE_COUNT", 1, 10));

        DEFAULT_ACHIEVEMENTS.put("NOTE_COLLECTOR", new Achievement("NOTE_COLLECTOR", "Note Collector",
                "Create 10 notes", "📚", "learning", "NOTE_COUNT", 10, 30));

        DEFAULT_ACHIEVEMENTS.put("KNOWLEDGE_MASTER", new Achievement("KNOWLEDGE_MASTER", "Knowledge Master",
                "Create 50 notes", "🏆", "learning", "NOTE_COUNT", 50, 100));

        DEFAULT_ACHIEVEMENTS.put("FIRST_REVIEW", new Achievement("FIRST_REVIEW", "Review Beginner",
                "Complete first review", "🔄", "review", "REVIEW_COUNT", 1, 10));

        DEFAULT_ACHIEVEMENTS.put("REVIEW_MASTER", new Achievement("REVIEW_MASTER", "Review Master",
                "Complete 50 reviews", "📖", "review", "REVIEW_COUNT", 50, 50));

        DEFAULT_ACHIEVEMENTS.put("REVIEW_GURU", new Achievement("REVIEW_GURU", "Review Guru",
                "Complete 200 reviews", "🎓", "review", "REVIEW_COUNT", 200, 150));

        DEFAULT_ACHIEVEMENTS.put("STREAK_3", new Achievement("STREAK_3", "Starter",
                "Study for 3 consecutive days", "🔥", "streak", "STREAK_DAYS", 3, 20));

        DEFAULT_ACHIEVEMENTS.put("STREAK_7", new Achievement("STREAK_7", "Persistent",
                "Study for 7 consecutive days", "💪", "streak", "STREAK_DAYS", 7, 50));

        DEFAULT_ACHIEVEMENTS.put("STREAK_30", new Achievement("STREAK_30", "Monthly Learner",
                "Study for 30 consecutive days", "🌟", "streak", "STREAK_DAYS", 30, 200));

        DEFAULT_ACHIEVEMENTS.put("FIRST_EXAM", new Achievement("FIRST_EXAM", "First Exam",
                "Complete first exam", "📝", "exam", "EXAM_COUNT", 1, 15));

        DEFAULT_ACHIEVEMENTS.put("PERFECT_SCORE", new Achievement("PERFECT_SCORE", "Perfect Score",
                "Get perfect score in exam", "💯", "exam", "PERFECT_EXAM", 1, 100));

        DEFAULT_ACHIEVEMENTS.put("SUBJECT_CREATOR", new Achievement("SUBJECT_CREATOR", "Subject Creator",
                "Create 5 subjects", "📋", "learning", "SUBJECT_COUNT", 5, 40));
    }

    @Override
    public List<Achievement> getAllAchievements(Long userId) {
        return achievementMapper.findAllWithUserProgress(userId);
    }

    @Override
    public List<Achievement> getAchievementsByCategory(Long userId, String category) {
        return achievementMapper.findByCategoryWithUserProgress(userId, category);
    }

    @Override
    public Map<String, Object> getUserAchievementStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        int completedCount = achievementMapper.countCompletedByUserId(userId);
        Integer totalPoints = achievementMapper.sumPointsByUserId(userId);

        DailyStreak streak = dailyStreakMapper.findByUserId(userId);

        stats.put("completedCount", completedCount);
        stats.put("totalPoints", totalPoints != null ? totalPoints : 0);
        stats.put("currentStreak", streak != null ? streak.getCurrentStreak() : 0);
        stats.put("longestStreak", streak != null ? streak.getLongestStreak() : 0);

        List<Achievement> allAchievements = achievementMapper.findAll();
        stats.put("totalAchievements", allAchievements.size());

        return stats;
    }

    @Override
    @Transactional
    public void checkAndUnlockAchievements(Long userId) {
        recordLearningActivity(userId);
        recordReviewActivity(userId);
        recordExamCompleted(userId);
        recordStreakActivity(userId);
    }

    @Override
    @Transactional
    public void recordLearningActivity(Long userId) {
        checkNoteAchievements(userId);
        checkSubjectAchievements(userId);
    }

    @Override
    @Transactional
    public void recordReviewActivity(Long userId) {
        int reviewCount = learningRecordMapper.countTodayReviewsByUserId(userId);

        checkAchievement(userId, "FIRST_REVIEW", reviewCount);
        checkAchievement(userId, "REVIEW_MASTER", reviewCount);
        checkAchievement(userId, "REVIEW_GURU", reviewCount);
    }

    @Override
    @Transactional
    public void recordExamCompleted(Long userId) {
        // Exam achievements will be checked from exam service
    }

    @Override
    @Transactional
    public void recordStreakActivity(Long userId) {
        LocalDate today = LocalDate.now();
        DailyStreak streak = dailyStreakMapper.findByUserId(userId);

        if (streak == null) {
            streak = new DailyStreak(userId);
            streak.setCurrentStreak(1);
            streak.setLongestStreak(1);
            streak.setLastActivityDate(today);
            dailyStreakMapper.insert(streak);
        } else {
            LocalDate lastDate = streak.getLastActivityDate();
            if (lastDate != null) {
                if (lastDate.equals(today.minusDays(1))) {
                    streak.setCurrentStreak(streak.getCurrentStreak() + 1);
                } else if (!lastDate.equals(today)) {
                    streak.setCurrentStreak(1);
                }
            } else {
                streak.setCurrentStreak(1);
            }

            if (streak.getCurrentStreak() > streak.getLongestStreak()) {
                streak.setLongestStreak(streak.getCurrentStreak());
            }

            streak.setLastActivityDate(today);
            dailyStreakMapper.update(streak);
        }

        checkAchievement(userId, "STREAK_3", streak.getCurrentStreak());
        checkAchievement(userId, "STREAK_7", streak.getCurrentStreak());
        checkAchievement(userId, "STREAK_30", streak.getCurrentStreak());
    }

    @Override
    public void initializeDefaultAchievements() {
        for (Achievement achievement : DEFAULT_ACHIEVEMENTS.values()) {
            Achievement existing = achievementMapper.findByCode(achievement.getCode());
            if (existing == null) {
                achievementMapper.insert(achievement);
            }
        }
    }

    private void checkNoteAchievements(Long userId) {
        int noteCount = learningRecordMapper.countByUserId(userId);

        checkAchievement(userId, "FIRST_NOTE", noteCount);
        checkAchievement(userId, "NOTE_COLLECTOR", noteCount);
        checkAchievement(userId, "KNOWLEDGE_MASTER", noteCount);
    }

    private void checkSubjectAchievements(Long userId) {
        List<?> subjects = subjectMapper.findAllByUserId(userId);
        int subjectCount = subjects != null ? subjects.size() : 0;

        checkAchievement(userId, "SUBJECT_CREATOR", subjectCount);
    }

    private void checkAchievement(Long userId, String code, int currentValue) {
        Achievement achievement = achievementMapper.findByCode(code);
        if (achievement == null) return;

        Object userAchievement = achievementMapper.findUserAchievement(userId, achievement.getId());
        if (userAchievement != null) return;

        if (currentValue >= achievement.getRequirementValue()) {
            achievementMapper.insertUserAchievement(userId, achievement.getId(), currentValue);
        }
    }

    public void checkExamAchievement(Long userId, int score, int maxScore) {
        checkAchievement(userId, "FIRST_EXAM", 1);

        if (maxScore > 0 && score == maxScore) {
            checkAchievement(userId, "PERFECT_SCORE", 1);
        }
    }
}