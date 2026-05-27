package com.example.demo.mapper;

import com.example.demo.entity.DailyStreak;
import org.apache.ibatis.annotations.*;

@Mapper
public interface DailyStreakMapper {

    @Select("SELECT * FROM daily_streak WHERE user_id = #{userId}")
    DailyStreak findByUserId(@Param("userId") Long userId);

    @Insert("INSERT INTO daily_streak (user_id, current_streak, longest_streak, last_activity_date) " +
            "VALUES (#{userId}, #{currentStreak}, #{longestStreak}, #{lastActivityDate})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(DailyStreak dailyStreak);

    @Update("UPDATE daily_streak SET current_streak = #{currentStreak}, longest_streak = #{longestStreak}, " +
            "last_activity_date = #{lastActivityDate}, update_time = CURRENT_TIMESTAMP " +
            "WHERE user_id = #{userId}")
    int update(DailyStreak dailyStreak);

    @Select("SELECT COUNT(*) FROM daily_streak WHERE user_id = #{userId} AND current_streak >= #{days}")
    int countByUserIdAndStreak(@Param("userId") Long userId, @Param("days") Integer days);
}