-- ============================================================
-- v2.0.0 重置脚本 - administrator
-- 危险：会删除 administrator 全量脚本中定义的全部表。
-- 使用方式：先执行本脚本，再执行 v2.0.0_administrator.full.sql 重建。
-- 不要与升级脚本混用；执行前请自行备份。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `administrator_i18n_message`;
DROP TABLE IF EXISTS `administrator_i18n_language`;
DROP TABLE IF EXISTS `administrator_user_role`;
DROP TABLE IF EXISTS `administrator_role_menu`;
DROP TABLE IF EXISTS `administrator_menu`;
DROP TABLE IF EXISTS `administrator_role`;
DROP TABLE IF EXISTS `administrator_user`;
DROP TABLE IF EXISTS `administrator_user_menu`;
DROP TABLE IF EXISTS `administrator_dept`;

SET FOREIGN_KEY_CHECKS = 1;
