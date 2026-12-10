-- ============================================================
-- v2.0.0 全量脚本 - administrator
-- 平台管理系统独立 schema 快照：administrator_* 表与种子数据
-- 手工维护文件；修改后同步更新 release/CHECKSUMS.txt
-- ============================================================

CREATE TABLE IF NOT EXISTS `sys_sql_log` (
    `system` varchar(32) NOT NULL,
    `scope` varchar(16) NOT NULL,
    `version` varchar(32) NOT NULL,
    `script_name` varchar(128) NOT NULL,
    `applied_time` datetime NOT NULL,
    `applied_by` varchar(64) DEFAULT NULL,
    PRIMARY KEY (`system`, `scope`, `version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SQL 脚本执行台账';

create table `administrator_user` (
`id` int not null auto_increment comment '主键',
`login_name` varchar(30)  not null comment '登录帐号',
`login_pwd` varchar(64)  not null comment '登录密码',
`actual_name` varchar(30)  not null comment '用户名称',
`email` varchar(300)  default null comment 'email',
`administrator_flag` tinyint(0) not null default 0 comment '是否为超级管理员: 0 不是，1是',
`last_login_time` datetime default null comment '最近一次登录时间',
`pwd_reset_time` datetime default null comment '最后一次修改密码时间',
 `description` varchar(200) default null comment '描述',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`)
)  comment='管理端 用户';


CREATE TABLE IF NOT EXISTS `administrator_role` (
`id`                  int   NOT NULL AUTO_INCREMENT COMMENT 'ID',
`name`                varchar(30)  NOT NULL                COMMENT '名称',
`code`                varchar(30)  NOT NULL                COMMENT '编码',
`description`         varchar(200) DEFAULT NULL            COMMENT '描述',
`sort`                int          NOT NULL DEFAULT 999    COMMENT '排序',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
PRIMARY KEY (`id`)
)  COMMENT='管理端角色表';

CREATE TABLE IF NOT EXISTS `administrator_role_menu` (
`id` int NOT NULL AUTO_INCREMENT COMMENT '主键id',
`role_id` int NOT NULL COMMENT '角色id',
`menu_id` int NOT NULL COMMENT '菜单id',
`created_time` datetime NOT NULL COMMENT '创建时间',
PRIMARY KEY (`id`),
UNIQUE KEY `uk_administrator_role_menu` (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理端角色-菜单';

CREATE TABLE IF NOT EXISTS `administrator_user_role` (
`id` int NOT NULL AUTO_INCREMENT COMMENT '主键id',
`user_id` int NOT NULL COMMENT '用户id',
`role_id` int NOT NULL COMMENT '角色id',
`created_time` datetime NOT NULL COMMENT '创建时间',
PRIMARY KEY (`id`),
UNIQUE KEY `uk_administrator_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理端用户-角色';

CREATE TABLE IF NOT EXISTS `administrator_menu` (
`id` int not null auto_increment comment '菜单id',
`menu_name` varchar(200) not null comment '菜单名称',
`menu_type` int(0) not null comment '类型 1/目录 2/菜单 3/功能',
`parent_id` int not null comment '父菜单id',
`sort` int(0) null default null comment '显示顺序',
`perms_type` int(0) null default null comment '权限类型',
`code` text null comment '后端权限字符串',
`context_menu_id` int null default null comment '功能点关联菜单id',
`frame_flag` tinyint(1) not null default 0 comment '是否为外链',
`frame_url` text null comment '外链地址',
`cache_flag` tinyint(1) not null default 0 comment '是否缓存',
`visible_flag` tinyint(1) not null default 1 comment '显示状态',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`application_code` varchar(64) not null default 'administrator' comment '应用code（管理端）',
primary key (`id`) using btree
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 comment = '管理端菜单表';

-- 后台管理菜单与权限
INSERT INTO `administrator_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES
(300, '后台管理', 1, 0, 1, NULL, 'administrator:group', NULL, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(301, '用户管理', 2, 300, 1, NULL, 'administrator:user:page', 301, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(302, '角色管理', 2, 300, 2, NULL, 'administrator:role:page', 302, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30001, '用户读权限', 3, 301, 1, 1, 'administrator:user:read', 301, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30002, '用户写权限', 3, 301, 2, 1, 'administrator:user:write', 301, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30003, '角色读权限', 3, 302, 1, 1, 'administrator:role:read', 302, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30004, '角色写权限', 3, 302, 2, 1, 'administrator:role:write', 302, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator');

INSERT INTO `administrator_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES
(303, '国际化文案管理', 2, 300, 3, NULL, 'administrator:i18n:page', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30005, '国际化读权限', 3, 303, 1, 1, 'administrator:i18n:read', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30006, '国际化新增权限', 3, 303, 2, 1, 'administrator:i18n:add', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30007, '国际化编辑权限', 3, 303, 3, 1, 'administrator:i18n:edit', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30008, '国际化删除权限', 3, 303, 4, 1, 'administrator:i18n:delete', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30009, '国际化发布权限', 3, 303, 5, 1, 'administrator:i18n:publish', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30010, '国际化缓存刷新权限', 3, 303, 6, 1, 'administrator:i18n:refresh', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30011, '国际化导入权限', 3, 303, 7, 1, 'administrator:i18n:import', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator'),
(30012, '国际化导出权限', 3, 303, 8, 1, 'administrator:i18n:export', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'administrator');

INSERT INTO `administrator_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `administrator_flag`, `last_login_time`, `pwd_reset_time`, `description`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (null, 'administrator', '$2a$12$zdqcJ.ow6/XBX8U4NV1wN.cn.n/1eLs1LEEsdiUHY4occgsiDavHG', 'Terry', '1@sina.com', 1, null, null, '这是内置的人员', 0, sysdate(), 0, sysdate(), 0, 0);

-- 普通管理员示例：权限来自 administrator_role
INSERT INTO `administrator_user` (`login_name`, `login_pwd`, `actual_name`, `email`, `administrator_flag`, `description`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`)
VALUES ('manager', '$2a$12$ZfcrKBFIrvg8U1WAzOK9NulftyscQQ/mxCb7gPw6epUh7CbQVaI1u', '普通管理员', 'manager@mcdull.io', 0, '后台管理演示账号', 0, sysdate(), 0, sysdate(), 0, 0);
SET @normal_admin_id = LAST_INSERT_ID();
INSERT INTO `administrator_role` (`id`, `name`, `code`, `description`, `sort`, `created_time`, `updated_time`, `del_flag`) VALUES (1, '超级管理员', 'super_admin', '系统内置角色', 0, sysdate(), sysdate(), 0);
INSERT INTO `administrator_role` (`name`, `code`, `description`, `sort`, `created_time`, `updated_time`, `del_flag`)
VALUES ('普通管理员', 'normal_admin', '后台管理演示角色', 999, sysdate(), sysdate(), 0);
SET @normal_admin_role_id = LAST_INSERT_ID();
INSERT INTO `administrator_role_menu` (`role_id`, `menu_id`, `created_time`) VALUES
(@normal_admin_role_id, 300, sysdate()),
(@normal_admin_role_id, 301, sysdate()),
(@normal_admin_role_id, 302, sysdate()),
(@normal_admin_role_id, 303, sysdate()),
(@normal_admin_role_id, 30005, sysdate()),
(@normal_admin_role_id, 30006, sysdate()),
(@normal_admin_role_id, 30007, sysdate()),
(@normal_admin_role_id, 30008, sysdate()),
(@normal_admin_role_id, 30009, sysdate()),
(@normal_admin_role_id, 30010, sysdate()),
(@normal_admin_role_id, 30011, sysdate()),
(@normal_admin_role_id, 30012, sysdate()),
(@normal_admin_role_id, 500, sysdate()),
(@normal_admin_role_id, 510, sysdate());
INSERT INTO `administrator_user_role` (`user_id`, `role_id`, `created_time`)
VALUES (@normal_admin_id, @normal_admin_role_id, sysdate());

INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(500, '租户管理', 2, 300, 1, 1, 'administrator:tenant:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(507, '租户配置工作台', 2, 500, 8, 1, 'administrator:tenant:workspace:page', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(510, '数据源配置', 2, 300, 2, 1, 'administrator:datasource:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(501, '查询', 3, 500, 1, 1, 'administrator:tenant:query', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(502, '写操作', 3, 500, 2, 1, 'administrator:tenant:write', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(503, '删除租户', 3, 500, 3, 1, 'administrator:tenant:delete', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(504, '初始化', 3, 500, 4, 1, 'administrator:tenant:init', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(505, '配置租户用户', 3, 500, 5, 1, 'administrator:tenant:write', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(506, '配置菜单白名单', 3, 500, 6, 1, 'administrator:tenant:write', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(511, '查询', 3, 510, 1, 1, 'administrator:datasource:query', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(512, '写操作', 3, 510, 2, 1, 'administrator:datasource:write', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(513, '删除数据源', 3, 510, 3, 1, 'administrator:datasource:delete', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');
INSERT IGNORE INTO `administrator_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(514, '测试连接', 3, 510, 4, 1, 'administrator:datasource:test', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'administrator');

create table `administrator_i18n_language` (
`id` int not null auto_increment comment '主键',
`language_code` varchar(30) not null comment '语言代码, 与前端 locale 一致: en_US, zh_CN',
`language_name` varchar(30) not null comment '显示的名称',
`sort` int not null comment '排序',
`description` varchar(200) default null comment '描述',
`is_default` tinyint(0) not null default 0 comment '是否默认语言（true/是 false/否）',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`),
unique key `uk_language_code` (`language_code`)
)  comment='管理端 国际化支持的语种';

create table `administrator_i18n_message` (
`id` int not null auto_increment comment '主键',
`scope` varchar(16) not null comment '范围: frontend/backend/framework',
`application_code` varchar(32) not null comment '应用编码: system/administrator/workflow/framework',
`key_code` varchar(128) not null comment '键代码',
`message_json` json not null comment '消息json: {"en_US":"English Text","zh_CN":"中文文本"}',
`publish` tinyint(0) not null default 0 comment '是否发布',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`),
unique key `uk_scope_app_key` (`scope`, `application_code`, `key_code`)
)  comment='管理端 国际化对应翻译文本';

INSERT IGNORE INTO `administrator_i18n_language` (`id`, `language_code`, `language_name`, `sort`, `description`, `is_default`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES
(1, 'zh_CN', '简体中文', 1, '默认语言', 1, 1, sysdate(), NULL, NULL, 0, 0),
(2, 'en_US', 'English', 2, '英文', 0, 1, sysdate(), NULL, NULL, 0, 0);

INSERT IGNORE INTO `administrator_i18n_message` (`id`, `scope`, `application_code`, `key_code`, `message_json`, `publish`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES
(1, 'frontend', 'administrator', 'administrator.menu.i18n.page', '{"zh_CN":"国际化文案管理","en_US":"I18n Management"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(2, 'frontend', 'administrator', 'administrator.i18n.manage.title', '{"zh_CN":"国际化文案管理","en_US":"I18n Management"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(3, 'frontend', 'administrator', 'administrator.i18n.manage.message.tab', '{"zh_CN":"文案管理","en_US":"Messages"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(4, 'frontend', 'administrator', 'administrator.i18n.manage.language.tab', '{"zh_CN":"语言管理","en_US":"Languages"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(5, 'frontend', 'administrator', 'administrator.i18n.manage.untranslated', '{"zh_CN":"未翻译","en_US":"Untranslated"}', 1, 1, sysdate(), NULL, NULL, 0, 0);

INSERT IGNORE INTO sys_sql_log(`system`, `scope`, `version`, `script_name`, `applied_time`) VALUES ('administrator', 'master', 'v2.0.0', 'v2.0.0_administrator.full', NOW());
