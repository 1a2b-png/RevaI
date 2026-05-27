package com.example.demo.mapper;

import com.example.demo.entity.Achievement;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AchievementMapper {

    @Select("SELECT * FROM achievements ORDER BY category, points")
    List<Achievement> findAll();

    @Select("SELECT * FROM achievements WHERE id = #{id}")
    Achievement findById(@Param("id") Long id);

    @Select("SELECT * FROM achievements WHERE code = #{code}")
    Achievement findByCode(@Param("code") String code);

    @Select("SELECT * FROM achievements WHERE category = #{category}")
    List<Achievement> findByCategory(@Param("category") String category);

    @Insert("INSERT INTO achievements (code, name, description, icon, category, requirement_type, requirement_value, points) " +
            "VALUES (#{code}, #{name}, #{description}, #{icon}, #{category}, #{requirementType}, #{requirementValue}, #{points})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Achievement achievement);

    @Select("SELECT a.*, ua.unlocked_at, ua.progress, ua.is_completed as completed, " +
            "CASE WHEN ua.id IS NOT NULL THEN TRUE ELSE FALSE END as unlocked " +
            "FROM achievements a " +
            "LEFT JOIN user_achievements ua ON a.id = ua.achievement_id AND ua.user_id = #{userId} " +
            "ORDER BY a.category, a.points")
    List<Achievement> findAllWithUserProgress(@Param("userId") Long userId);

    @Select("SELECT a.*, ua.unlocked_at, ua.progress, ua.is_completed as completed, " +
            "CASE WHEN ua.id IS NOT NULL THEN TRUE ELSE FALSE END as unlocked " +
            "FROM achievements a " +
            "LEFT JOIN user_achievements ua ON a.id = ua.achievement_id AND ua.user_id = #{userId} " +
            "WHERE a.category = #{category} " +
            "ORDER BY a.points")
    List<Achievement> findByCategoryWithUserProgress(@Param("userId") Long userId, @Param("category") String category);

    @Insert("INSERT INTO user_achievements (user_id, achievement_id, unlocked_at, progress, is_completed) " +
            "VALUES (#{userId}, #{achievementId}, CURRENT_TIMESTAMP, #{progress}, TRUE)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUserAchievement(@Param("userId") Long userId, @Param("achievementId") Long achievementId, @Param("progress") Integer progress);

    @Update("UPDATE user_achievements SET progress = #{progress}, is_completed = #{isCompleted} " +
            "WHERE user_id = #{userId} AND achievement_id = #{achievementId}")
    int updateUserAchievementProgress(@Param("userId") Long userId, @Param("achievementId") Long achievementId,
                                       @Param("progress") Integer progress, @Param("isCompleted") Boolean isCompleted);

    @Select("SELECT * FROM user_achievements WHERE user_id = #{userId} AND achievement_id = #{achievementId}")
    Object findUserAchievement(@Param("userId") Long userId, @Param("achievementId") Long achievementId);

    @Select("SELECT COUNT(*) FROM user_achievements WHERE user_id = #{userId} AND is_completed = TRUE")
    int countCompletedByUserId(@Param("userId") Long userId);

    @Select("SELECT SUM(a.points) FROM achievements a " +
            "INNER JOIN user_achievements ua ON a.id = ua.achievement_id " +
            "WHERE ua.user_id = #{userId} AND ua.is_completed = TRUE")
    Integer sumPointsByUserId(@Param("userId") Long userId);
}