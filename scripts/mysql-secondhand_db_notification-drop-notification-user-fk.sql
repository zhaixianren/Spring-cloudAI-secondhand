-- 微服务拆分后：通知接收人 user_id 来自 secondhand_db_user.user。
-- secondhand_db_notification.notification 如果仍外键引用本库 user 表，会导致插入通知失败。
-- 当前现象：notification 库 user 表为空，notification.user_id 外键约束拦截写入。
--
-- 先检查：
--   USE secondhand_db_notification;
--   SHOW CREATE TABLE `notification`;
--   SELECT COUNT(*) AS user_count FROM `user`;
--
-- 执行以下语句删除错误外键（若已删除会报不存在，可忽略）：

USE secondhand_db_notification;

-- 如果外键不存在也要避免初始化失败：先判断再 DROP
SET @fk_exists := (
  SELECT COUNT(*)
  FROM information_schema.KEY_COLUMN_USAGE
  WHERE TABLE_SCHEMA = 'secondhand_db_notification'
    AND TABLE_NAME = 'notification'
    AND CONSTRAINT_NAME = 'notification_ibfk_1'
);

SET @sql := IF(
  @fk_exists > 0,
  'ALTER TABLE `notification` DROP FOREIGN KEY `notification_ibfk_1`;',
  'SELECT 1;'
);

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 可选：删除无用索引（如果存在）
-- ALTER TABLE `notification` DROP INDEX `idx_user`;
-- ALTER TABLE `notification` DROP INDEX `idx_user_read`;

-- 验证：
-- 1) 再次 SHOW CREATE TABLE `notification`; 确认无 CONSTRAINT notification_ibfk_1
-- 2) 下单后检查：
--    SELECT notification_id,user_id,type,title,create_time
--    FROM `notification` ORDER BY notification_id DESC LIMIT 20;
