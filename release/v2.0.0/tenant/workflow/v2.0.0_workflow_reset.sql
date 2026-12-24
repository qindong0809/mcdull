-- ============================================================
-- v2.0.0 重置脚本 - workflow
-- 危险：会删除 v2.0.0_workflow.full.sql 中定义的全部表（含 sys_sql_log 台账）。
-- 使用方式：先执行本脚本，再执行 v2.0.0_workflow.full.sql 重建表结构。
-- 不要与升级脚本混用；执行前请自行备份。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `workflow_idempotency`;
DROP TABLE IF EXISTS `flow_event_outbox`;
DROP TABLE IF EXISTS `flow_user`;
DROP TABLE IF EXISTS `flow_his_task`;
DROP TABLE IF EXISTS `flow_task`;
DROP TABLE IF EXISTS `flow_instance`;
DROP TABLE IF EXISTS `flow_skip`;
DROP TABLE IF EXISTS `flow_node`;
DROP TABLE IF EXISTS `flow_definition`;
DROP TABLE IF EXISTS `sys_sql_log`;

SET FOREIGN_KEY_CHECKS = 1;
