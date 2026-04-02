-- campus second-hand platform（闲人二手）MySQL 初始建表脚本
-- 说明：
-- 1) 该脚本用于补齐仓库中缺失的“数据库初始化脚本”。
-- 2) 采用 CREATE TABLE IF NOT EXISTS，便于重复执行（不会覆盖已有数据）。
-- 3) 微服务拆分后各服务使用不同数据库：
--    - secondhand_db_user：user / user_address / follow / collect / credit_log ...
--    - secondhand_db_goods：goods / goods_image / goods_category / recommend_log ...
--    - secondhand_db_order：`order` / coupon_record ...
--    - secondhand_db_chat：chat_session / chat_message ...
--    - secondhand_db_notification：notification ...
--    - secondhand_db_rating：goods_rating + （rating 服务的最小依赖）`order`
--
-- 你现有的脚本：
-- - scripts/mysql-secondhand_db_order-create-coupon-record-table.sql：已包含 coupon_record 的建表
-- - scripts/mysql-secondhand_db_notification-drop-notification-user-fk.sql：已包含 notification 外键清理（若你历史库里有外键）

SET NAMES utf8mb4;

-- =========
-- User DB
-- =========
CREATE DATABASE IF NOT EXISTS `secondhand_db_user`
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `secondhand_db_user`;

-- user 表：user 作为保留字，需要用反引号
CREATE TABLE IF NOT EXISTS `user` (
  `user_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `phone` VARCHAR(32) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `nickname` VARCHAR(64) NOT NULL,
  `avatar_url` VARCHAR(255) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `role` TINYINT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_user_phone` (`phone`),
  KEY `idx_user_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_address` (
  `address_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `receiver_name` VARCHAR(64) NOT NULL,
  `receiver_phone` VARCHAR(32) NOT NULL,
  `receiver_address` VARCHAR(255) NOT NULL,
  `is_default` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`address_id`),
  KEY `idx_user_address_user` (`user_id`),
  KEY `idx_user_address_default` (`user_id`, `is_default`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `follow` (
  `follow_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `follower_id` INT UNSIGNED NOT NULL,
  `following_id` INT UNSIGNED NOT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`follow_id`),
  UNIQUE KEY `uk_follow_pair` (`follower_id`, `following_id`),
  KEY `idx_follow_following` (`following_id`),
  KEY `idx_follow_follower` (`follower_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `collect` (
  `collect_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `goods_id` INT UNSIGNED NOT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`collect_id`),
  UNIQUE KEY `uk_collect_pair` (`user_id`, `goods_id`),
  KEY `idx_collect_user` (`user_id`),
  KEY `idx_collect_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `credit_log` (
  `log_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `score_change` TINYINT DEFAULT NULL,
  `reason` VARCHAR(255) DEFAULT NULL,
  `operator_id` INT UNSIGNED DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `idx_credit_log_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 当前代码未强依赖该表，但 README 里列出信用分表结构；保留建表
CREATE TABLE IF NOT EXISTS `credit_score` (
  `credit_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `credit_score` TINYINT DEFAULT NULL,
  `completion_rate` DECIMAL(10,4) DEFAULT NULL,
  `dispute_rate` DECIMAL(10,4) DEFAULT NULL,
  `last_update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`credit_id`),
  UNIQUE KEY `uk_credit_score_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- system_config / recommend_log / trade 当前未强依赖，但预留建表便于后续扩展
CREATE TABLE IF NOT EXISTS `system_config` (
  `config_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `config_key` VARCHAR(128) NOT NULL,
  `config_value` TEXT,
  `config_desc` VARCHAR(255) DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`config_id`),
  UNIQUE KEY `uk_system_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `trade` (
  `trade_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `goods_id` INT UNSIGNED NOT NULL,
  `seller_id` INT UNSIGNED NOT NULL,
  `buyer_id` INT UNSIGNED NOT NULL,
  `trade_price` DECIMAL(10,2) NOT NULL DEFAULT 0,
  `trade_status` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`trade_id`),
  KEY `idx_trade_buyer` (`buyer_id`),
  KEY `idx_trade_seller` (`seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- ==================
-- Goods DB
-- ==================
CREATE DATABASE IF NOT EXISTS `secondhand_db_goods`
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `secondhand_db_goods`;

CREATE TABLE IF NOT EXISTS `goods_category` (
  `category_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category_name` VARCHAR(128) NOT NULL,
  `parent_id` INT UNSIGNED NOT NULL DEFAULT 0,
  `sort_order` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`category_id`),
  KEY `idx_goods_category_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `goods` (
  `goods_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `category_id` INT UNSIGNED NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `description` TEXT NOT NULL,
  `price` DECIMAL(10,2) NOT NULL DEFAULT 0,
  `original_price` DECIMAL(10,2) NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 0, -- 0待审核/1在售/3下架/4拒绝...
  `audit_reason` VARCHAR(255) DEFAULT NULL,
  `view_count` INT NOT NULL DEFAULT 0,
  `collect_count` INT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`goods_id`),
  KEY `idx_goods_status_create` (`status`, `create_time`),
  KEY `idx_goods_user` (`user_id`),
  KEY `idx_goods_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `goods_image` (
  `image_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `goods_id` INT UNSIGNED NOT NULL,
  `image_url` VARCHAR(255) NOT NULL,
  `sort_order` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`image_id`),
  KEY `idx_goods_image_goods` (`goods_id`),
  KEY `idx_goods_image_sort` (`goods_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 预留：推荐日志
CREATE TABLE IF NOT EXISTS `recommend_log` (
  `log_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `goods_id` INT UNSIGNED DEFAULT NULL,
  `image_url` VARCHAR(255) DEFAULT NULL,
  `recommend_goods_ids` TEXT,
  `recommend_type` TINYINT DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `idx_recommend_log_user` (`user_id`),
  KEY `idx_recommend_log_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- ==================
-- Order DB
-- ==================
CREATE DATABASE IF NOT EXISTS `secondhand_db_order`
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `secondhand_db_order`;

CREATE TABLE IF NOT EXISTS `order` (
  `order_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(64) NOT NULL,
  `buyer_id` INT UNSIGNED NOT NULL,
  `seller_id` INT UNSIGNED NOT NULL,
  `goods_id` INT UNSIGNED NOT NULL,
  `goods_title` VARCHAR(255) NOT NULL,
  `goods_price` DECIMAL(10,2) NOT NULL DEFAULT 0,
  `goods_image` VARCHAR(255) DEFAULT NULL,
  `receiver_name` VARCHAR(64) NOT NULL,
  `receiver_phone` VARCHAR(32) NOT NULL,
  `receiver_address` VARCHAR(255) NOT NULL,
  `order_status` TINYINT NOT NULL DEFAULT 0, -- 0待付款/1待发货/2已发货/3已完成/4已取消
  `remark` VARCHAR(255) DEFAULT NULL,
  `pay_time` DATETIME DEFAULT NULL,
  `ship_time` DATETIME DEFAULT NULL,
  `complete_time` DATETIME DEFAULT NULL,
  `cancel_time` DATETIME DEFAULT NULL,
  `cancel_reason` VARCHAR(255) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`order_id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_buyer` (`buyer_id`, `create_time`),
  KEY `idx_order_seller` (`seller_id`, `create_time`),
  KEY `idx_order_goods_status` (`goods_id`, `order_status`),
  KEY `idx_order_complete_time` (`complete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 优惠券记录表（避免依赖现有脚本时漏建）
CREATE TABLE IF NOT EXISTS `coupon_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL COMMENT '领券用户ID（每人仅一条）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=已领取未使用，2=已使用',
  `claimed_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  `used_time` DATETIME NULL DEFAULT NULL COMMENT '使用时间',
  `used_order_id` INT UNSIGNED NULL DEFAULT NULL COMMENT '使用该券的订单ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_user` (`user_id`),
  KEY `idx_coupon_status` (`status`),
  KEY `idx_coupon_used_order` (`used_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- ==================
-- Chat DB
-- ==================
CREATE DATABASE IF NOT EXISTS `secondhand_db_chat`
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `secondhand_db_chat`;

CREATE TABLE IF NOT EXISTS `chat_session` (
  `session_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user1_id` INT UNSIGNED NOT NULL,
  `user2_id` INT UNSIGNED NOT NULL,
  `goods_id` INT UNSIGNED DEFAULT NULL,
  `last_message` VARCHAR(512) DEFAULT NULL,
  `last_message_time` DATETIME DEFAULT NULL,
  `user1_unread` INT NOT NULL DEFAULT 0,
  `user2_unread` INT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`session_id`),
  KEY `idx_chat_session_user1` (`user1_id`, `last_message_time`),
  KEY `idx_chat_session_user2` (`user2_id`, `last_message_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `chat_message` (
  `message_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `session_id` INT UNSIGNED NOT NULL,
  `sender_id` INT UNSIGNED NOT NULL,
  `receiver_id` INT UNSIGNED NOT NULL,
  `content` TEXT,
  `message_type` TINYINT DEFAULT NULL,
  `is_read` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`message_id`),
  KEY `idx_chat_message_session` (`session_id`, `create_time`),
  KEY `idx_chat_message_receiver` (`receiver_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- ==================
-- Notification DB
-- ==================
CREATE DATABASE IF NOT EXISTS `secondhand_db_notification`
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `secondhand_db_notification`;

CREATE TABLE IF NOT EXISTS `notification` (
  `notification_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `type` VARCHAR(64) NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `content` TEXT,
  `related_id` INT UNSIGNED DEFAULT NULL,
  `related_type` VARCHAR(64) DEFAULT NULL,
  `action_url` VARCHAR(255) DEFAULT NULL,
  `is_read` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`notification_id`),
  KEY `idx_notification_user` (`user_id`, `create_time`),
  KEY `idx_notification_unread` (`user_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- ==================
-- Rating DB
-- ==================
CREATE DATABASE IF NOT EXISTS `secondhand_db_rating`
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `secondhand_db_rating`;

-- rating 服务需要查询 order 表（GoodsRatingMapper 用 OrderMapper 查询 `order`）
CREATE TABLE IF NOT EXISTS `order` (
  `order_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_no` VARCHAR(64) NOT NULL,
  `buyer_id` INT UNSIGNED NOT NULL,
  `seller_id` INT UNSIGNED NOT NULL,
  `goods_id` INT UNSIGNED NOT NULL,
  `goods_title` VARCHAR(255) NOT NULL,
  `goods_price` DECIMAL(10,2) NOT NULL DEFAULT 0,
  `goods_image` VARCHAR(255) DEFAULT NULL,
  `receiver_name` VARCHAR(64) NOT NULL,
  `receiver_phone` VARCHAR(32) NOT NULL,
  `receiver_address` VARCHAR(255) NOT NULL,
  `order_status` TINYINT NOT NULL DEFAULT 0,
  `remark` VARCHAR(255) DEFAULT NULL,
  `pay_time` DATETIME DEFAULT NULL,
  `ship_time` DATETIME DEFAULT NULL,
  `complete_time` DATETIME DEFAULT NULL,
  `cancel_time` DATETIME DEFAULT NULL,
  `cancel_reason` VARCHAR(255) DEFAULT NULL,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`order_id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_buyer` (`buyer_id`, `create_time`),
  KEY `idx_order_seller` (`seller_id`, `create_time`),
  KEY `idx_order_goods_status` (`goods_id`, `order_status`),
  KEY `idx_order_complete_time` (`complete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `goods_rating` (
  `rating_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id` INT UNSIGNED NOT NULL,
  `goods_id` INT UNSIGNED NOT NULL,
  `buyer_id` INT UNSIGNED NOT NULL,
  `seller_id` INT UNSIGNED NOT NULL,
  `rating` TINYINT NOT NULL DEFAULT 5,
  `comment` VARCHAR(255) DEFAULT NULL,
  `is_auto` TINYINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`rating_id`),
  UNIQUE KEY `uk_goods_rating_order` (`order_id`),
  KEY `idx_goods_rating_seller` (`seller_id`),
  KEY `idx_goods_rating_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE utf8mb4_unicode_ci;

-- =========
-- End
-- =========

