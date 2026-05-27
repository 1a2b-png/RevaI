package com.example.demo.mapper;

import com.example.demo.entity.WeeklyLearningStats;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface WeeklyLearningStatsMapper {

    @Select("SELECT * FROM weekly_learning_stats WHERE user_id = #{userId} AND stat_date BETWEEN #{startDate} AND #{endDate} ORDER BY stat_date ASC")
    List<WeeklyLearningStats> findByUserIdAndDateRange(@Param("userId") Long userId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("SELECT * FROM weekly_learning_stats WHERE user_id = #{userId} AND stat_date = #{statDate}")
    WeeklyLearningStats findByUserIdAndDate(@Param("userId") Long userId, @Param("statDate") LocalDate statDate);

    @Insert("INSERT INTO weekly_learning_stats (user_id, stat_date, learning_count, review_count) VALUES (#{userId}, #{statDate}, #{learningCount}, #{reviewCount})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WeeklyLearningStats stats);

    @Update("UPDATE weekly_learning_stats SET learning_count = #{learningCount}, review_count = #{reviewCount}, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int update(WeeklyLearningStats stats);
}
