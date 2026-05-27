-- =============================================================================
-- RevAI Database Schema
-- 该脚本由 Spring Boot 在启动时自动执行，无需手动运行
-- 使用 CREATE TABLE IF NOT EXISTS 保证幂等，重复启动安全
-- 统一使用 utf8mb4_unicode_ci，兼容 MySQL 5.7+ / 8.0+
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 用户体系
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `email` VARCHAR(100) DEFAULT NULL,
  `bio` TEXT,
  `avatar` VARCHAR(255) DEFAULT NULL,
  `last_active_time` DATETIME DEFAULT NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_username` (`username`),
  KEY `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 学习内容：学科 + 笔记
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `subjects` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `description` TEXT,
  `user_id` BIGINT NOT NULL,
  `visibility` VARCHAR(10) NOT NULL DEFAULT 'private',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `source_subject_id` BIGINT DEFAULT NULL COMMENT '克隆来源 subject 的 id',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_visibility` (`visibility`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `notes` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(200) NOT NULL,
  `content` TEXT,
  `subject_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  `group_id` BIGINT DEFAULT NULL,
  `is_locked` TINYINT(1) DEFAULT 0,
  `locked_by_user_id` BIGINT DEFAULT NULL,
  `locked_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_subject_id` (`subject_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_group_id` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 群组协作
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `groups` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `creator_id` BIGINT NOT NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_groups_name` (`name`),
  KEY `idx_creator_id` (`creator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `group_members` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `group_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `permission_type` VARCHAR(20) NOT NULL DEFAULT 'view',
  `join_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_user` (`group_id`, `user_id`),
  KEY `idx_group_id` (`group_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 笔记附属：编辑历史、访问权限
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `note_edit_history` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `note_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `editor_username` VARCHAR(50) DEFAULT NULL,
  `old_title` VARCHAR(200) DEFAULT NULL,
  `new_title` VARCHAR(200) DEFAULT NULL,
  `old_content` LONGTEXT,
  `new_content` LONGTEXT,
  `change_summary` VARCHAR(255) DEFAULT NULL,
  `edit_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_note_id` (`note_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `note_permissions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `note_id` BIGINT NOT NULL,
  `group_id` BIGINT DEFAULT NULL,
  `user_id` BIGINT DEFAULT NULL,
  `permission_type` VARCHAR(20) NOT NULL DEFAULT 'view',
  `created_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_note_group` (`note_id`, `group_id`),
  KEY `idx_note_id` (`note_id`),
  KEY `idx_group_id` (`group_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_permissions_type` (`permission_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 考试系统
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `exams` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(200) NOT NULL,
  `note_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `total_questions` INT DEFAULT 0,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_note_id` (`note_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `questions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `exam_id` BIGINT NOT NULL,
  `title` TEXT NOT NULL,
  `type` VARCHAR(50) NOT NULL,
  `points` INT DEFAULT 0,
  `correct_answer` TEXT,
  `options` TEXT COMMENT 'JSON 格式：[{"value":"A","label":"A","text":"选项内容"},...]',
  `explanation` TEXT COMMENT '题目解析',
  PRIMARY KEY (`id`),
  KEY `idx_exam_id` (`exam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `exam_attempts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `exam_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `total_score` INT DEFAULT 0,
  `max_score` INT DEFAULT 0,
  `percentage` DECIMAL(5,2) DEFAULT 0.00,
  `submit_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_exam_id` (`exam_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_submit_time` (`submit_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `exam_answers` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `exam_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `question_id` BIGINT NOT NULL,
  `answer` TEXT,
  `score` INT DEFAULT 0,
  `submit_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_exam_id` (`exam_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_question_id` (`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `exam_sm2_stats` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `exam_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `ease_factor` DECIMAL(3,2) DEFAULT 2.50,
  `interval_days` INT DEFAULT 1,
  `last_review_date` DATETIME DEFAULT NULL,
  `next_review_date` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_exam_user` (`exam_id`, `user_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_next_review_date` (`next_review_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 学习记录 / SM2 复习
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `learning_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `note_id` BIGINT DEFAULT NULL,
  `subject_id` BIGINT DEFAULT NULL,
  `note_title` VARCHAR(200) DEFAULT NULL,
  `content_summary` TEXT,
  `question_id` BIGINT DEFAULT NULL,
  `correct_answer` TEXT,
  `user_wrong_answer` TEXT,
  `explanation` TEXT,
  `source_exam_id` VARCHAR(50) DEFAULT NULL,
  `ease_factor` DECIMAL(3,2) DEFAULT 2.50,
  `interval_days` INT DEFAULT 1,
  `review_count` INT DEFAULT 0,
  `last_review_date` TIMESTAMP NULL DEFAULT NULL,
  `next_review_date` TIMESTAMP NULL DEFAULT NULL,
  `point_index` INT DEFAULT 0,
  `record_type` VARCHAR(20) NOT NULL DEFAULT 'note',
  `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_note_point` (`user_id`, `note_id`, `point_index`),
  KEY `idx_note_id` (`note_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_next_review_date` (`next_review_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `note_view_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `note_id` BIGINT NOT NULL,
  `subject_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `note_title` VARCHAR(255) NOT NULL COMMENT '笔记标题',
  `view_count` INT DEFAULT 1 COMMENT '浏览次数',
  `first_viewed_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '首次浏览时间',
  `last_viewed_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后浏览时间',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_note` (`user_id`, `note_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_note_id` (`note_id`),
  KEY `idx_last_viewed_at` (`last_viewed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='笔记浏览记录表';

CREATE TABLE IF NOT EXISTS `weekly_learning_stats` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `stat_date` DATE NOT NULL,
  `learning_count` INT DEFAULT 0,
  `review_count` INT DEFAULT 0,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_weekly_stats_user_date` (`user_id`, `stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 成就系统
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `achievements` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(50) NOT NULL,
  `name` VARCHAR(100) NOT NULL,
  `description` VARCHAR(255) DEFAULT NULL,
  `icon` VARCHAR(50) DEFAULT 'default',
  `category` VARCHAR(20) NOT NULL DEFAULT 'learning',
  `requirement_type` VARCHAR(30) NOT NULL,
  `requirement_value` INT NOT NULL DEFAULT 1,
  `points` INT DEFAULT 10,
  `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_achievements_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_achievements` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `achievement_id` BIGINT NOT NULL,
  `unlocked_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `progress` INT DEFAULT 0,
  `is_completed` TINYINT(1) DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_achievement` (`user_id`, `achievement_id`),
  KEY `idx_achievement_id` (`achievement_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `daily_streak` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `current_streak` INT DEFAULT 0,
  `longest_streak` INT DEFAULT 0,
  `last_activity_date` DATE DEFAULT NULL,
  `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_daily_streak_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;