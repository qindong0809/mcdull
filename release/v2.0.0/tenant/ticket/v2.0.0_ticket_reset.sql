-- ============================================================
-- v2.0.0 重置脚本 - ticket
-- 危险：会删除 v2.0.0_ticket.full.sql 中定义的全部表（不含租户库共享台账 sys_sql_log，该表由 workflow 脚本创建/重置，详见 ORDER.txt）。
-- 使用方式：先执行本脚本，再执行 v2.0.0_ticket.full.sql 重建表结构与种子数据。
-- 不要与升级脚本混用；执行前请自行备份。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `tk_knowledge_article`;
DROP TABLE IF EXISTS `tk_ticket_idempotency`;
DROP TABLE IF EXISTS `tk_ticket_integration_task`;
DROP TABLE IF EXISTS `tk_ticket_attachment`;
DROP TABLE IF EXISTS `tk_ticket_comment`;
DROP TABLE IF EXISTS `tk_ticket_assignment`;
DROP TABLE IF EXISTS `tk_ticket_group_member`;
DROP TABLE IF EXISTS `tk_ticket_group`;
DROP TABLE IF EXISTS `tk_ticket_sla_policy`;
DROP TABLE IF EXISTS `tk_ticket_approval_ref`;
DROP TABLE IF EXISTS `tk_ticket_approval_binding`;
DROP TABLE IF EXISTS `tk_ticket_form_version`;
DROP TABLE IF EXISTS `tk_ticket_form_definition`;
DROP TABLE IF EXISTS `tk_ticket_type`;
DROP TABLE IF EXISTS `tk_ticket_sla_record`;
DROP TABLE IF EXISTS `tk_ticket_status_transition`;
DROP TABLE IF EXISTS `tk_ticket_form_data`;
DROP TABLE IF EXISTS `tk_ticket_seq`;
DROP TABLE IF EXISTS `tk_ticket`;
DROP TABLE IF EXISTS `tk_service_catalog`;
DROP TABLE IF EXISTS `tk_service_category`;

SET FOREIGN_KEY_CHECKS = 1;
