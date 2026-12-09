-- ============================================================
-- v2.0.0 增量脚本 - workflow 系统
-- 用途：从上一版本升级到 v2.0.0；在已执行过旧版本的库上执行
-- 注意：全量建库请使用 v2.0.0_workflow.full.sql，不要执行本文件
-- ============================================================

-- 在此填写本次版本的增量 DDL / DML，要求可重复执行：
--   CREATE TABLE IF NOT EXISTS ...
--   ALTER TABLE ... ADD COLUMN IF NOT EXISTS ...（MySQL 5.7 需用 information_schema 守卫）
--   INSERT IGNORE INTO ... / INSERT ... ON DUPLICATE KEY UPDATE ...

-- outbox relay：租约字段（PROCESSING 状态的崩溃回收依据）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'flow_event_outbox' AND COLUMN_NAME = 'locked_at'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE `flow_event_outbox` ADD COLUMN `locked_at` datetime DEFAULT NULL COMMENT ''投递租约到期时间'' AFTER `next_retry_time`',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- outbox 回调路由：flow_code 字段（回调下游的路由键）
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'flow_event_outbox' AND COLUMN_NAME = 'flow_code'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE `flow_event_outbox` ADD COLUMN `flow_code` varchar(100) DEFAULT NULL COMMENT ''流程编码，回调路由键'' AFTER `event_type`',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT IGNORE INTO sys_sql_log(system, scope, version, script_name, applied_time)
VALUES ('workflow', 'master', 'v2.0.0', 'v2.0.0_workflow_upgrade', NOW());
