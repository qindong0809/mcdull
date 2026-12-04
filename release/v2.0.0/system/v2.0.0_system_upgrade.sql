-- ============================================================
-- v2.0.0 增量脚本 - system 系统
-- 用途：从上一版本升级到 v2.0.0；在已执行过旧版本的库上执行
-- 注意：全量建库请使用 v2.0.0_system.full.sql，不要执行本文件
-- ============================================================

-- 在此填写本次版本的增量 DDL / DML，要求可重复执行：
--   CREATE TABLE IF NOT EXISTS ...
--   ALTER TABLE ... ADD COLUMN IF NOT EXISTS ...（MySQL 5.7 需用 information_schema 守卫）
--   INSERT IGNORE INTO ... / INSERT ... ON DUPLICATE KEY UPDATE ...

-- 示例（取消注释后按实际改写）：
-- ALTER TABLE `sys_user` ADD COLUMN `new_col` varchar(64) default null comment '新字段';

-- 将 sys_menu.api_perms 重命名为 code（MySQL 5.7 兼容，可重复执行）
SET @schema_name = DATABASE();
SET @old_col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name AND TABLE_NAME = 'sys_menu' AND COLUMN_NAME = 'api_perms'
);
SET @new_col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name AND TABLE_NAME = 'sys_menu' AND COLUMN_NAME = 'code'
);
SET @rename_sql = IF(@old_col_exists > 0 AND @new_col_exists = 0,
    'ALTER TABLE `sys_menu` CHANGE COLUMN `api_perms` `code` text NULL COMMENT ''后端权限字符串''',
    'SELECT 1');
PREPARE stmt FROM @rename_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 新增“租户与数据源”父级目录，并将租户管理、数据源配置挂载到该目录下（可重复执行）
INSERT IGNORE INTO `sys_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `path`, `component`, `perms_type`,
 `code`, `web_perms`, `icon`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(515, '租户与数据源', 1, 50, 7, NULL, NULL, NULL,
 NULL, NULL, 'AppstoreOutlined', NULL, 0, NULL,
 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');

UPDATE `sys_menu`
SET `parent_id` = 515,
    `sort` = CASE `id` WHEN 500 THEN 1 WHEN 510 THEN 2 ELSE `sort` END
WHERE `id` IN (500, 510);

-- 菜单、按钮权限与路由/组件路径统一改为 administrator 前缀（可重复执行）
UPDATE `sys_menu`
SET `application_code` = 'administrator',
    `code` = REPLACE(`code`, 'system:tenant:', 'administrator:tenant:'),
    `web_perms` = REPLACE(`web_perms`, 'system:tenant:', 'administrator:tenant:'),
    `path` = REPLACE(`path`, '/system/tenant', '/administrator/tenant'),
    `component` = REPLACE(`component`, '/system/tenant', '/administrator/tenant')
WHERE `id` BETWEEN 500 AND 507;

UPDATE `sys_menu`
SET `application_code` = 'administrator',
    `code` = REPLACE(`code`, 'system:datasource:', 'administrator:datasource:'),
    `web_perms` = REPLACE(`web_perms`, 'system:datasource:', 'administrator:datasource:'),
    `path` = REPLACE(`path`, '/system/datasource', '/administrator/datasource'),
    `component` = REPLACE(`component`, '/system/datasource', '/administrator/datasource')
WHERE `id` BETWEEN 510 AND 514;

INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `created_time`)
SELECT 1, m.id, sysdate()
FROM `sys_menu` m
WHERE m.id = 515
  AND m.del_flag = 0
  AND NOT EXISTS (
      SELECT 1 FROM `sys_role_menu` rm
      WHERE rm.role_id = 1 AND rm.menu_id = m.id AND rm.del_flag = 0
  );

-- 自定义角色若已有任一子菜单权限，也需要补上父目录权限，否则菜单树不会展示
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `created_time`)
SELECT DISTINCT rm.role_id, 515, sysdate()
FROM `sys_role_menu` rm
WHERE rm.menu_id IN (500, 510)
  AND rm.del_flag = 0
  AND rm.role_id <> 1
  AND NOT EXISTS (
      SELECT 1 FROM `sys_role_menu` r
      WHERE r.role_id = rm.role_id AND r.menu_id = 515 AND r.del_flag = 0
  );

INSERT IGNORE INTO sys_sql_log(system, scope, version, script_name, applied_time)
VALUES ('system', 'master', 'v2.0.0', 'v2.0.0_system_upgrade', NOW());
