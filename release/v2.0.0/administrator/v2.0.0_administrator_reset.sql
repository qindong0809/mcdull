-- ============================================================
-- v2.0.0 重置脚本 - administrator
-- 危险：会删除 administrator 全量脚本中定义的全部表。
-- 使用方式：先执行本脚本，再执行 v2.0.0_administrator.full.sql 重建。
-- 不要与升级脚本混用；执行前请自行备份。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `platform_tenant_init_task`;
DROP TABLE IF EXISTS `platform_tenant_menu`;
DROP TABLE IF EXISTS `platform_tenant_user`;
DROP TABLE IF EXISTS `platform_datasource`;
DROP TABLE IF EXISTS `platform_tenant`;
DROP TABLE IF EXISTS `scheduler_task_execution`;
DROP TABLE IF EXISTS `scheduled_tasks`;
DROP TABLE IF EXISTS `platform_i18n_message`;
DROP TABLE IF EXISTS `platform_i18n_language`;
DROP TABLE IF EXISTS `platform_user_role`;
DROP TABLE IF EXISTS `platform_role_menu`;
DROP TABLE IF EXISTS `platform_menu`;
DROP TABLE IF EXISTS `platform_role`;
DROP TABLE IF EXISTS `platform_user`;
DROP TABLE IF EXISTS `platform_user_menu`;
DROP TABLE IF EXISTS `platform_dept`;
DROP TABLE IF EXISTS `sys_sql_log`;

SET FOREIGN_KEY_CHECKS = 1;
