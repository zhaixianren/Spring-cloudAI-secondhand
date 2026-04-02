-- 优惠券记录表（用于持久化抢券与用券状态）
-- 库：secondhand_db_order

USE secondhand_db_order;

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
  KEY `idx_status` (`status`),
  KEY `idx_used_order` (`used_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券领取与使用记录';

