-- 为现有国际化文案表补充 application_code，并将唯一键调整为 scope + application_code + key_code

ALTER TABLE `administrator_i18n_message`
ADD COLUMN `application_code` varchar(32) NOT NULL DEFAULT '' COMMENT '应用编码: system/administrator/workflow/framework' AFTER `scope`;

UPDATE `administrator_i18n_message`
SET `application_code` = SUBSTRING_INDEX(`key_code`, '.', 1)
WHERE `application_code` = '';

UPDATE `administrator_i18n_message`
SET `application_code` = 'framework'
WHERE `application_code` = '' AND `scope` = 'framework';

ALTER TABLE `administrator_i18n_message`
DROP INDEX `uk_scope_key_code`,
ADD UNIQUE KEY `uk_scope_app_key` (`scope`, `application_code`, `key_code`);

INSERT IGNORE INTO sys_sql_log(`system`, `scope`, `version`, `script_name`, `applied_time`) VALUES ('system', 'master', 'v2.0.0', 'v2.0.0_i18n_application_code', NOW());
