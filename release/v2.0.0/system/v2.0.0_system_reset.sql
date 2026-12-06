-- ============================================================
-- v2.0.0 重置脚本 - system
-- 危险：会删除 v2.0.0_system.full.sql 中定义的全部表（含 sys_sql_log 台账）。
-- 使用方式：先执行本脚本，再执行 v2.0.0_system.full.sql 重建表结构与种子数据。
-- 不要与 *_upgrade.sql 混用；执行前请自行备份。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `scheduler_task_execution`;
DROP TABLE IF EXISTS `scheduled_tasks`;
DROP TABLE IF EXISTS `sys_tenant_init_task`;
DROP TABLE IF EXISTS `sys_tenant_menu`;
DROP TABLE IF EXISTS `sys_tenant_user`;
DROP TABLE IF EXISTS `sys_datasource`;
DROP TABLE IF EXISTS `sys_tenant`;
DROP TABLE IF EXISTS `sys_user_filter`;
DROP TABLE IF EXISTS `blaze_order_detail`;
DROP TABLE IF EXISTS `sys_user_config`;
DROP TABLE IF EXISTS `blaze_order`;
DROP TABLE IF EXISTS `blaze_talent_certificate`;
DROP TABLE IF EXISTS `blaze_talent`;
DROP TABLE IF EXISTS `blaze_certificate_requirements`;
DROP TABLE IF EXISTS `sys_biz_audit_field`;
DROP TABLE IF EXISTS `sys_biz_audit`;
DROP TABLE IF EXISTS `sys_form_record_item`;
DROP TABLE IF EXISTS `sys_form_record`;
DROP TABLE IF EXISTS `sys_form_item`;
DROP TABLE IF EXISTS `sys_form`;
DROP TABLE IF EXISTS `sys_message`;
DROP TABLE IF EXISTS `sys_info`;
DROP TABLE IF EXISTS `sys_email_send_history`;
DROP TABLE IF EXISTS `sys_login_locked`;
DROP TABLE IF EXISTS `sys_password_policy`;
DROP TABLE IF EXISTS `sys_serial_number_record`;
DROP TABLE IF EXISTS `sys_serial_number`;
DROP TABLE IF EXISTS `sys_oa_enterprise`;
DROP TABLE IF EXISTS `sys_notice_view_record`;
DROP TABLE IF EXISTS `sys_notice_visible_range`;
DROP TABLE IF EXISTS `sys_notice_type`;
DROP TABLE IF EXISTS `sys_notice`;
DROP TABLE IF EXISTS `sys_operate_log`;
DROP TABLE IF EXISTS `sys_login_log`;
DROP TABLE IF EXISTS `sys_code_generator_config`;
DROP TABLE IF EXISTS `sys_feedback`;
DROP TABLE IF EXISTS `sys_change_log`;
DROP TABLE IF EXISTS `sys_help_doc_view_record`;
DROP TABLE IF EXISTS `sys_help_doc_relation`;
DROP TABLE IF EXISTS `sys_help_doc`;
DROP TABLE IF EXISTS `sys_help_doc_catalog`;
DROP TABLE IF EXISTS `sys_table_column`;
DROP TABLE IF EXISTS `sys_folder`;
DROP TABLE IF EXISTS `sys_file_biz`;
DROP TABLE IF EXISTS `sys_file`;
DROP TABLE IF EXISTS `sys_config`;
DROP TABLE IF EXISTS `sys_dict_value`;
DROP TABLE IF EXISTS `sys_dict_key`;
DROP TABLE IF EXISTS `sys_role_data_scope`;
DROP TABLE IF EXISTS `sys_role_user`;
DROP TABLE IF EXISTS `sys_role_menu`;
DROP TABLE IF EXISTS `sys_menu`;
DROP TABLE IF EXISTS `sys_department`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `administrator_role`;
DROP TABLE IF EXISTS `administrator_user_menu`;
DROP TABLE IF EXISTS `administrator_dept`;
DROP TABLE IF EXISTS `administrator_user`;
DROP TABLE IF EXISTS `administrator_i18n_message`;
DROP TABLE IF EXISTS `administrator_i18n_language`;
DROP TABLE IF EXISTS `sys_sql_log`;

SET FOREIGN_KEY_CHECKS = 1;
