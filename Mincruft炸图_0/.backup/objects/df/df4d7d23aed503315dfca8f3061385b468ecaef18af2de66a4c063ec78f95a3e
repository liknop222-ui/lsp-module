-- ============================================
-- 方块联机 · MariaDB 数据库架构
-- ============================================

CREATE DATABASE IF NOT EXISTS `block_game` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `block_game`;

-- 用户表
CREATE TABLE IF NOT EXISTS `users` (
    `id` INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(32) NOT NULL UNIQUE,
    `password_hash` VARCHAR(255) NOT NULL,
    `token` VARCHAR(64) DEFAULT NULL UNIQUE,
    `avatar_skin` VARCHAR(24) DEFAULT 'steve' COMMENT '预设皮肤: steve/alex/doctor/police/custom',
    `avatar_color` VARCHAR(7) DEFAULT '#F5C6A0' COMMENT '肤色',
    `avatar_face_url` VARCHAR(512) DEFAULT NULL COMMENT '自定义脸部图片URL',
    `level` INT UNSIGNED DEFAULT 1,
    `experience` INT UNSIGNED DEFAULT 0,
    `total_blocks_broken` INT UNSIGNED DEFAULT 0,
    `total_games` INT UNSIGNED DEFAULT 0,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `last_login` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_token` (`token`),
    INDEX `idx_username` (`username`)
) ENGINE=InnoDB;

-- 房间表
CREATE TABLE IF NOT EXISTS `rooms` (
    `id` INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    `room_code` VARCHAR(8) NOT NULL UNIQUE COMMENT '6位房间号',
    `host_user_id` INT UNSIGNED DEFAULT NULL,
    `room_name` VARCHAR(64) DEFAULT '新房间',
    `is_public` TINYINT(1) DEFAULT 0,
    `max_players` TINYINT UNSIGNED DEFAULT 5,
    `current_players` TINYINT UNSIGNED DEFAULT 0,
    `game_mode` VARCHAR(32) DEFAULT 'creative' COMMENT 'creative/survival/battle/race/parkour/build',
    `map_seed` INT DEFAULT 0,
    `status` ENUM('waiting','playing','ended') DEFAULT 'waiting',
    `world_data` LONGTEXT DEFAULT NULL COMMENT 'JSON: 世界方块数据(差异)',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_room_code` (`room_code`),
    INDEX `idx_status` (`status`),
    INDEX `idx_public` (`is_public`, `status`),
    FOREIGN KEY (`host_user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 房间玩家
CREATE TABLE IF NOT EXISTS `room_players` (
    `id` INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    `room_id` INT UNSIGNED NOT NULL,
    `user_id` INT UNSIGNED DEFAULT NULL,
    `player_name` VARCHAR(32) NOT NULL,
    `avatar_skin` VARCHAR(24) DEFAULT 'steve',
    `avatar_color` VARCHAR(7) DEFAULT '#F5C6A0',
    `avatar_face_url` VARCHAR(512) DEFAULT NULL,
    `position_x` FLOAT DEFAULT 0,
    `position_y` FLOAT DEFAULT 10,
    `position_z` FLOAT DEFAULT 0,
    `rotation_y` FLOAT DEFAULT 0,
    `health` FLOAT DEFAULT 100,
    `score` INT DEFAULT 0,
    `is_ready` TINYINT(1) DEFAULT 0,
    `is_online` TINYINT(1) DEFAULT 1,
    `joined_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `last_sync` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (`room_id`) REFERENCES `rooms`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    UNIQUE KEY `uk_room_user` (`room_id`, `user_id`)
) ENGINE=InnoDB;

-- 聊天消息
CREATE TABLE IF NOT EXISTS `chat_messages` (
    `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    `room_id` INT UNSIGNED NOT NULL,
    `sender_name` VARCHAR(32) NOT NULL,
    `message` TEXT NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`room_id`) REFERENCES `rooms`(`id`) ON DELETE CASCADE,
    INDEX `idx_room_time` (`room_id`, `created_at`)
) ENGINE=InnoDB;

-- 世界备份(用于恢复)
CREATE TABLE IF NOT EXISTS `world_backups` (
    `id` INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    `room_id` INT UNSIGNED NOT NULL,
    `world_data` LONGTEXT NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`room_id`) REFERENCES `rooms`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Cron定时清理过期房间
DELIMITER //
CREATE EVENT IF NOT EXISTS `evt_cleanup_rooms`
ON SCHEDULE EVERY 5 MINUTE
DO
BEGIN
    DELETE FROM `rooms` WHERE `status` = 'ended' AND `updated_at` < DATE_SUB(NOW(), INTERVAL 1 HOUR);
    DELETE FROM `room_players` WHERE `is_online` = 0 AND `last_sync` < DATE_SUB(NOW(), INTERVAL 5 MINUTE);
END//
DELIMITER ;
