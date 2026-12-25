-- ============================================================
-- v2.0.0 重置脚本 - administrator
-- 危险：会删除 v2.0.0_administrator.full.sql 中定义的全部表（含 sys_sql_log 台账）。
-- 使用方式：先执行本脚本，再执行 v2.0.0_administrator.full.sql 重建表结构与种子数据。
-- 不要与 *_upgrade.sql 混用；执行前请自行备份。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- 业务系统表（sys_* / blaze_*）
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
DROP TABLE IF EXISTS `sys_operate_log`;
DROP TABLE IF EXISTS `sys_login_log`;
DROP TABLE IF EXISTS `sys_feedback`;
DROP TABLE IF EXISTS `sys_change_log`;
DROP TABLE IF EXISTS `sys_table_column`;
DROP TABLE IF EXISTS `sys_folder`;
DROP TABLE IF EXISTS `sys_file_biz`;
DROP TABLE IF EXISTS `sys_file`;
DROP TABLE IF EXISTS `sys_file_task`;
DROP TABLE IF EXISTS `sys_file_task_entry`;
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

-- 平台管理系统表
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
