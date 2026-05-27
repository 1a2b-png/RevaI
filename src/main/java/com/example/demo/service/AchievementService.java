package com.example.demo.service;

import com.example.demo.entity.Achievement;

import java.util.List;
import java.util.Map;

public interface AchievementService {

    List<Achievement> getAllAchievements(Long userId);

    List<Achievement> getAchievementsByCategory(Long userId, String category);

    Map<String, Object> getUserAchievementStats(Long userId);

    void checkAndUnlockAchievements(Long userId);

    void recordLearningActivity(Long userId);

    void recordReviewActivity(Long userId);

    void recordExamCompleted(Long userId);

    void recordStreakActivity(Long userId);

    void initializeDefaultAchievements();
}