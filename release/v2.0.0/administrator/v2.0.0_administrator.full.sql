-- ============================================================
-- v2.0.0 全量脚本 - administrator
-- 平台管理系统独立 schema 快照：platform_* 表与种子数据，以及 master 库 sys_menu 租户业务菜单全局目录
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

create table `platform_user` (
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


CREATE TABLE IF NOT EXISTS `platform_role` (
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

CREATE TABLE IF NOT EXISTS `platform_role_menu` (
`id` int NOT NULL AUTO_INCREMENT COMMENT '主键id',
`role_id` int NOT NULL COMMENT '角色id',
`menu_id` int NOT NULL COMMENT '菜单id',
`created_time` datetime NOT NULL COMMENT '创建时间',
PRIMARY KEY (`id`),
UNIQUE KEY `uk_administrator_role_menu` (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理端角色-菜单';

CREATE TABLE IF NOT EXISTS `platform_user_role` (
`id` int NOT NULL AUTO_INCREMENT COMMENT '主键id',
`user_id` int NOT NULL COMMENT '用户id',
`role_id` int NOT NULL COMMENT '角色id',
`created_time` datetime NOT NULL COMMENT '创建时间',
PRIMARY KEY (`id`),
UNIQUE KEY `uk_administrator_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理端用户-角色';

CREATE TABLE IF NOT EXISTS `platform_menu` (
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
`application_code` varchar(64) not null default 'platform' comment '应用code（管理端）',
primary key (`id`) using btree
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 comment = '管理端菜单表';

-- 统一调度库表（平台端定时任务管理；调度数据源为 system 管理库，即本库）
CREATE TABLE IF NOT EXISTS scheduled_tasks (
    task_name            VARCHAR(100)  NOT NULL,
    task_instance        VARCHAR(100)  NOT NULL,
    task_data            BLOB,
    execution_time       DATETIME(6)   NULL,
    picked               TINYINT(1)    NOT NULL DEFAULT 0,
    picked_by            VARCHAR(100)  NULL,
    last_success         DATETIME(6)   NULL,
    last_failure         DATETIME(6)   NULL,
    consecutive_failures INT           NOT NULL DEFAULT 0,
    last_heartbeat       DATETIME(6)   NULL,
    version              INT           NOT NULL,
    PRIMARY KEY (task_name, task_instance)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '定时任务调度状态';

CREATE TABLE IF NOT EXISTS scheduler_task_execution (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    task_name       VARCHAR(100)  NOT NULL COMMENT '任务名称，对应 scheduled_tasks.task_name',
    task_instance   VARCHAR(100)  NOT NULL COMMENT '任务实例，对应 scheduled_tasks.task_instance',
    scheduled_at    DATETIME(6)   NULL COMMENT '计划执行时间',
    started_at      DATETIME(6)   NOT NULL COMMENT '实际开始时间',
    completed_at    DATETIME(6)   NULL COMMENT '完成时间',
    status          VARCHAR(16)   NOT NULL COMMENT '执行状态：RUNNING/SUCCESS/FAILED/LOST',
    executor_node   VARCHAR(128)  NULL COMMENT '执行节点（主机名）',
    failure_message VARCHAR(2000) NULL COMMENT '失败信息（异常类名 + message）',
    attempt_number  INT           NOT NULL DEFAULT 1 COMMENT '尝试次数',
    trace_id        VARCHAR(128)  NULL COMMENT '链路追踪ID',
    created_time    DATETIME(6)   NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_task_started (task_name, started_at),
    KEY idx_status_started (status, started_at),
    KEY idx_started (started_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '定时任务执行历史';

create table `platform_tenant` (
    `id`             int not null auto_increment comment '主键',
    `tenant_name`    varchar(128) not null comment '租户名称',
    `datasource_id`  int not null comment '数据源ID（platform_datasource.id）',
    `database_name`  varchar(64)  default null comment '数据库名称（初始化后自动赋值，不可修改）生成规则 tenant_{id}，同时作为路由 lookupKey',
    `owner_type`     tinyint      not null default 1 comment '归属类型：1=企业 2=团队 3=个人 4=试用 5=内部',
    `isolation_mode` tinyint      not null default 1 comment '隔离模式：1=独立库(当前支持) 2=共享库-行隔离(预留，需框架配套后开放)',
    `expire_time`    datetime     default null comment '到期时间（试用租户用；NULL=长期有效）',
    `init_status`    tinyint      not null default 0 comment '租户库初始化状态：0=未初始化 1=初始化中 2=成功 3=失败（初始化脚本统一放在指定目录与app一一对应）',
    `application_code`  varchar(512) default null comment '关联应用code JSON集合',
    `tenant_name_key` varchar(128) generated always as (case when `del_flag` = 0 then `tenant_name` else null end) stored comment '活跃租户名唯一键：删除后置 NULL 允许重建',
    `created_by`     int not null comment '创建人',
    `created_time`   datetime not null comment '创建时间',
    `updated_by`     int default null comment '更新人',
    `updated_time`   datetime default null comment '更新时间',
    `inactive`       tinyint(1) not null default 0 comment '状态（true=已失活 false=未失活）',
    `del_flag`       tinyint(1) not null default 0 comment '删除标识（true=已删除 false=未删除）',
    `remark`         varchar(512) default null comment '备注',
    primary key (`id`),
    unique key `uk_tenant_name_active` (`tenant_name_key`)
) comment = '租户主表';

create table `platform_datasource` (
    `id`               int not null auto_increment comment '主键',
    `datasource_name`  varchar(128) not null comment '数据源名称（下拉显示用）',
    `jdbc_url`         varchar(512) not null comment 'JDBC URL',
    `username`         varchar(64)  not null comment '数据库账号',
    `password_cipher`  varchar(512) not null comment '数据库密码密文（AES+Base64，密钥独立配置）',
    `created_by`       int not null comment '创建人',
    `created_time`     datetime not null comment '创建时间',
    `updated_by`       int default null comment '更新人',
    `updated_time`     datetime default null comment '更新时间',
    `inactive`         tinyint(1) not null default 0 comment '状态（true=已失活 false=未失活）',
    `del_flag`         tinyint(1) not null default 0 comment '删除标识',
    `remark`           varchar(512) default null comment '备注',
    primary key (`id`)
)  comment = '数据源配置表';

create table `platform_tenant_user` (
    `id`           int not null auto_increment comment '主键',
    `tenant_id`    int not null comment '租户ID',
    `user_id`      int not null comment '用户ID（sys_user.id）',
    `created_by`   int not null comment '创建人',
    `created_time` datetime not null comment '创建时间',
    `updated_by`   int default null comment '更新人',
    `updated_time` datetime default null comment '更新时间',
    `inactive`     tinyint(1) not null default 0 comment '状态',
    `del_flag`     tinyint(1) not null default 0 comment '删除标识',
    primary key (`id`),
    unique key `uk_tenant_user` (`tenant_id`, `user_id`)
) comment = '租户-用户关系';

create table `platform_tenant_menu` (
    `id`           int not null auto_increment comment '主键',
    `tenant_id`    int not null comment '租户ID',
    `menu_id`      int not null comment '菜单ID（sys_menu.id，master 库全局菜单树）',
    `created_by`   int not null comment '创建人',
    `created_time` datetime not null comment '创建时间',
    `updated_by`   int default null comment '更新人',
    `updated_time` datetime default null comment '更新时间',
    `inactive`     tinyint(1) not null default 0 comment '状态',
    `del_flag`     tinyint(1) not null default 0 comment '删除标识',
    primary key (`id`),
    unique key `uk_tenant_menu` (`tenant_id`, `menu_id`)
)  comment = '租户-菜单白名单';

CREATE TABLE IF NOT EXISTS `platform_tenant_init_task` (
    `id`               bigint not null auto_increment comment '主键',
    `task_no`          varchar(64) not null comment '任务号（SSE 订阅标识）',
    `tenant_id`        int not null comment '租户ID',
    `datasource_id`    int not null comment '数据源ID',
    `database_name`    varchar(64) not null comment '目标库名 tenant_{id}',
    `status`           tinyint not null default 0 comment '0运行中 1成功 2失败',
    `current_step_code` varchar(32) default null comment 'DB_EXISTS_CHECK/CREATE_DATABASE/APP_SCRIPT/WRITE_BACK/DONE',
    `progress`         int not null default 0 comment '进度 0-100',
    `database_created` tinyint not null default 0 comment '本次任务是否由系统创建数据库',
    `force_flag`       tinyint not null default 0 comment '是否重新初始化',
    `application_codes` text comment 'application_code JSON 数组字符串',
    `script_statuses`  text comment '各应用脚本执行状态 JSON',
    `step_logs`        text comment '初始化步骤日志 JSON 数组，供轮询重建进度日志',
    `error_code`       varchar(64) default null comment '错误码',
    `error_message`    varchar(512) default null comment '脱敏错误摘要',
    `started_time`     datetime default null comment '开始时间',
    `finished_time`    datetime default null comment '结束时间',
    `created_by`       int default null comment '创建人',
    `created_time`     datetime default null comment '创建时间',
    `updated_by`       int default null comment '更新人',
    `updated_time`     datetime default null comment '更新时间',
    `inactive`         tinyint(1) not null default 0 comment '状态',
    `del_flag`         tinyint(1) not null default 0 comment '删除标识',
    primary key (`id`),
    unique key `uk_init_task_no` (`task_no`),
    key `idx_init_task_tenant` (`tenant_id`, `status`)
) engine=InnoDB default charset=utf8mb4 comment='租户初始化任务记录';

-- 后台管理菜单与权限
INSERT INTO `platform_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES
(300, '后台管理', 1, 0, 1, NULL, 'platform:group', NULL, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(301, '用户管理', 2, 300, 1, NULL, 'platform:user:page', 301, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(302, '角色管理', 2, 300, 2, NULL, 'platform:role:page', 302, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30001, '用户读权限', 3, 301, 1, 1, 'platform:user:read', 301, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30002, '用户写权限', 3, 301, 2, 1, 'platform:user:write', 301, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30003, '角色读权限', 3, 302, 1, 1, 'platform:role:read', 302, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30004, '角色写权限', 3, 302, 2, 1, 'platform:role:write', 302, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform');

INSERT INTO `platform_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES
(303, '国际化文案管理', 2, 300, 3, NULL, 'platform:i18n:page', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30005, '国际化读权限', 3, 303, 1, 1, 'platform:i18n:read', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30006, '国际化新增权限', 3, 303, 2, 1, 'platform:i18n:add', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30007, '国际化编辑权限', 3, 303, 3, 1, 'platform:i18n:edit', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30008, '国际化删除权限', 3, 303, 4, 1, 'platform:i18n:delete', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30009, '国际化发布权限', 3, 303, 5, 1, 'platform:i18n:publish', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30010, '国际化缓存刷新权限', 3, 303, 6, 1, 'platform:i18n:refresh', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30011, '国际化导入权限', 3, 303, 7, 1, 'platform:i18n:import', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform'),
(30012, '国际化导出权限', 3, 303, 8, 1, 'platform:i18n:export', 303, 0, NULL, 0, 1, 0, 0, 0, sysdate(), NULL, NULL, 'platform');

INSERT INTO `platform_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `administrator_flag`, `last_login_time`, `pwd_reset_time`, `description`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (null, 'administrator', '$2a$12$zdqcJ.ow6/XBX8U4NV1wN.cn.n/1eLs1LEEsdiUHY4occgsiDavHG', 'Terry', '1@sina.com', 1, null, null, '这是内置的人员', 0, sysdate(), 0, sysdate(), 0, 0);

-- 普通管理员示例：权限来自 administrator_role
INSERT INTO `platform_user` (`login_name`, `login_pwd`, `actual_name`, `email`, `administrator_flag`, `description`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`)
VALUES ('manager', '$2a$12$ZfcrKBFIrvg8U1WAzOK9NulftyscQQ/mxCb7gPw6epUh7CbQVaI1u', '普通管理员', 'manager@mcdull.io', 0, '后台管理演示账号', 0, sysdate(), 0, sysdate(), 0, 0);
SET @normal_admin_id = LAST_INSERT_ID();
INSERT INTO `platform_role` (`id`, `name`, `code`, `description`, `sort`, `created_time`, `updated_time`, `del_flag`) VALUES (1, '超级管理员', 'super_admin', '系统内置角色', 0, sysdate(), sysdate(), 0);
INSERT INTO `platform_role` (`name`, `code`, `description`, `sort`, `created_time`, `updated_time`, `del_flag`)
VALUES ('普通管理员', 'normal_admin', '后台管理演示角色', 999, sysdate(), sysdate(), 0);
SET @normal_admin_role_id = LAST_INSERT_ID();
INSERT INTO `platform_role_menu` (`role_id`, `menu_id`, `created_time`) VALUES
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
INSERT INTO `platform_user_role` (`user_id`, `role_id`, `created_time`)
VALUES (@normal_admin_id, @normal_admin_role_id, sysdate());

INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(500, '租户管理', 2, 300, 1, 1, 'platform:tenant:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(507, '租户配置工作台', 2, 500, 8, 1, 'platform:tenant:workspace:page', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(510, '数据源配置', 2, 300, 2, 1, 'platform:datasource:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(501, '查询', 3, 500, 1, 1, 'platform:tenant:query', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(502, '写操作', 3, 500, 2, 1, 'platform:tenant:write', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(503, '删除租户', 3, 500, 3, 1, 'platform:tenant:delete', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(504, '初始化', 3, 500, 4, 1, 'platform:tenant:init', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(505, '配置租户用户', 3, 500, 5, 1, 'platform:tenant:write', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(506, '配置菜单白名单', 3, 500, 6, 1, 'platform:tenant:write', 500, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(511, '查询', 3, 510, 1, 1, 'platform:datasource:query', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(512, '写操作', 3, 510, 2, 1, 'platform:datasource:write', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(513, '删除数据源', 3, 510, 3, 1, 'platform:datasource:delete', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(514, '测试连接', 3, 510, 4, 1, 'platform:datasource:test', 510, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform');

create table `platform_i18n_language` (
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

create table `platform_i18n_message` (
`id` int not null auto_increment comment '主键',
`scope` varchar(16) not null comment '范围: frontend/backend/framework',
`application_code` varchar(32) not null comment '应用编码: system/platform/workflow/framework',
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

INSERT IGNORE INTO `platform_i18n_language` (`id`, `language_code`, `language_name`, `sort`, `description`, `is_default`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES
(1, 'zh_CN', '简体中文', 1, '默认语言', 1, 1, sysdate(), NULL, NULL, 0, 0),
(2, 'en_US', 'English', 2, '英文', 0, 1, sysdate(), NULL, NULL, 0, 0);

INSERT IGNORE INTO `platform_i18n_message` (`id`, `scope`, `application_code`, `key_code`, `message_json`, `publish`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES
(1, 'frontend', 'platform', 'platform.menu.i18n.page', '{"zh_CN":"国际化文案管理","en_US":"I18n Management"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(2, 'frontend', 'platform', 'platform.i18n.manage.title', '{"zh_CN":"国际化文案管理","en_US":"I18n Management"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(3, 'frontend', 'platform', 'platform.i18n.manage.message.tab', '{"zh_CN":"文案管理","en_US":"Messages"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(4, 'frontend', 'platform', 'platform.i18n.manage.language.tab', '{"zh_CN":"语言管理","en_US":"Languages"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(5, 'frontend', 'platform', 'platform.i18n.manage.untranslated', '{"zh_CN":"未翻译","en_US":"Untranslated"}', 1, 1, sysdate(), NULL, NULL, 0, 0);

-- 平台端定时任务管理菜单与权限
INSERT IGNORE INTO `platform_menu`
(`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`,
 `code`, `context_menu_id`, `frame_flag`, `frame_url`,
 `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`,
 `updated_by`, `updated_time`, `application_code`)
VALUES
(520, '定时任务管理', 2, 300, 4, NULL, 'platform:scheduler:page', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(30020, '任务查询', 3, 520, 1, 1, 'platform:scheduler:task:query', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(30021, '立即触发', 3, 520, 2, 1, 'platform:scheduler:task:trigger', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(30022, '暂停任务', 3, 520, 3, 1, 'platform:scheduler:task:pause', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(30023, '恢复任务', 3, 520, 4, 1, 'platform:scheduler:task:resume', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(30024, '执行记录查询', 3, 520, 5, 1, 'platform:scheduler:history:query', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(30025, '执行记录清理', 3, 520, 6, 1, 'platform:scheduler:history:purge', 520, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform');

-- 超级管理员与普通管理员默认拥有定时任务管理权限
INSERT IGNORE INTO `platform_role_menu` (`role_id`, `menu_id`, `created_time`)
SELECT r.id, m.id, sysdate()
FROM `platform_role` r
CROSS JOIN (
    SELECT 520 AS id UNION ALL SELECT 30020 UNION ALL SELECT 30021
    UNION ALL SELECT 30022 UNION ALL SELECT 30023 UNION ALL SELECT 30024 UNION ALL SELECT 30025
) m
WHERE r.code IN ('super_admin', 'normal_admin');

-- 业务端非部门成员菜单迁移至平台层（原 sys_menu 记录已移除）
-- 层级按原 parent_id 保留；ID 统一 +1000 避免与平台层现有 ID 冲突
-- 权限码已改为 platform 前缀：system:* -> platform:*，workflow:* -> platform:workflow:*
INSERT INTO `platform_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES
(1026, '菜单管理', 2, 1050, 1, NULL, 'platform:menu:page', NULL, 0, NULL, 1, 1, 0, 0, 2, sysdate(), NULL, NULL, 'platform'),
(1040, '写操作', 3, 1026, NULL, 1, 'platform:menu:write', 1026, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1041, '导出', 3, 1026, 3, 1, 'platform:menu:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1050, '系统设置', 1, 0, 6, NULL, 'platform:setting:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1080, '日志审计', 2, 1111, 3, NULL, 'platform:support:auditlog:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1081, '请求监控', 2, 1111, 3, NULL, 'platform:support:operatelog:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1082, '导出', 3, 1080, 3, 1, 'platform:biz_audit:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1087, '邮件记录', 2, 1111, 3, NULL, 'platform:support:emailhistory:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1093, '导出', 3, 1081, 3, 1, 'platform:operateLog:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1094, '导出', 3, 1087, 3, 1, 'platform:emails_send:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1096, '导出', 3, 1221, 3, 1, 'platform:session:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1098, '导出', 3, 1143, 3, 1, 'platform:loginLog:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1099, '导出', 3, 1242, 3, 1, 'platform:area:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1100, '导出', 3, 1109, 3, 1, 'platform:config:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1103, '导出', 3, 1152, 3, 1, 'platform:changeLog:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1104, '导出', 3, 1110, 3, 1, 'platform:support:dict:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1105, '导出', 3, 1133, 3, 1, 'platform:support:cache:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1109, '参数配置', 2, 1050, 3, NULL, 'platform:config:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1110, '数据字典', 2, 1050, 4, NULL, 'platform:setting:dict:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1111, '监控服务', 1, 0, 100, NULL, 'platform:monitor:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1114, '运维工具', 1, 0, 200, NULL, 'platform:ops:group', NULL, 0, NULL, 0, 1, 0, 1, 1, sysdate(), NULL, NULL, 'platform'),
(1117, 'Reload', 2, 1050, 12, NULL, 'platform:hook:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1122, '数据库监控', 2, 1111, 4, NULL, 'platform:support:druid:page', NULL, 1, 'http://mcdull.io:8090/druid', 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1130, '单号管理', 2, 1050, 6, NULL, 'platform:support:serialnumber:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1133, '缓存管理', 2, 1050, 11, NULL, 'platform:support:cache:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1143, '登录日志', 2, 1213, 2, NULL, 'platform:support:loginlog:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1148, '意见反馈', 2, 1218, 2, NULL, 'platform:feedback:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1152, '更新日志', 2, 1218, 3, NULL, 'platform:support:changelog:page', NULL, 0, NULL, 0, 1, 0, 0, 44, sysdate(), NULL, NULL, 'platform'),
(1153, '清除缓存', 3, 1133, 2, 1, 'platform:support:cache:delete', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1154, '获取缓存key', 3, 1133, 3, 1, 'platform:support:cache:list', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1156, '查看结果', 3, 1117, NULL, 1, 'platform:support:reload:result', 1117, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1157, '单号生成', 3, 1130, NULL, 1, 'platform:support:serialNumber:generate', 1130, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1158, '生成记录', 3, 1130, NULL, 1, 'platform:support:serialNumber:record', 1130, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1159, '新建', 3, 1110, NULL, 1, 'platform:support:dict:add', 1110, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1160, '编辑', 3, 1110, NULL, 1, 'platform:support:dict:edit', 1110, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1161, '批量删除', 3, 1110, NULL, 1, 'platform:support:dict:delete', 1110, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1162, '刷新缓存', 3, 1110, NULL, 1, 'platform:support:dict:refresh', 1110, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1163, '新建', 3, 1109, NULL, 1, 'platform:support:config:add', 1109, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1164, '编辑', 3, 1109, NULL, 1, 'platform:support:config:update', 1109, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1190, '查询', 3, 1152, NULL, 1, 'platform:support:changeLog:query', 1152, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1191, '新建', 3, 1152, NULL, 1, 'platform:support:changeLog:add', 1152, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1192, '批量删除', 3, 1152, NULL, 1, 'platform:support:changeLog:batchDelete', 1152, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1193, '文件管理', 2, 1050, 20, NULL, 'platform:support:file:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1198, '删除', 3, 1152, NULL, 1, 'platform:support:changeLog:delete', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1199, '查询', 3, 1109, NULL, 1, 'platform:support:config:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1200, '查询', 3, 1193, NULL, 1, 'platform:support:file:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1203, '查询', 3, 1143, NULL, 1, 'platform:support:loginLog:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1204, '查询', 3, 1081, NULL, 1, 'platform:support:operateLog:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1205, '详情', 3, 1081, NULL, 1, 'platform:support:operateLog:detail', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1206, '心跳监控', 2, 1111, 1, 1, 'platform:support:heartbeat:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1207, '更新', 3, 1152, NULL, 1, 'platform:support:changeLog:update', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1212, '查询', 3, 1117, NULL, 1, 'platform:support:reload:query', NULL, 0, NULL, 1, 1, 1, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1213, '网络安全', 1, 0, 5, 1, 'platform:security:group', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1214, '登录锁定', 2, 1213, 1, 1, 'platform:support:loginfail:page', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1218, '文档中心', 1, 0, 4, 1, 'platform:doc:group', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1221, '会话信息', 2, 1111, 1, 1, 'platform:monitor:session_read', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1222, '查询', 3, 1221, NULL, 1, 'platform:monitor:session_read', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1223, '强退', 3, 1221, NULL, 1, 'platform:monitor:session_kickout', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1225, '表单设计器', 1, 0, 0, 1, 'platform:form:group', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1226, '设计表单', 2, 1225, NULL, 1, 'platform:support:designer:page', NULL, 0, NULL, 1, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1229, '密码策略', 2, 1213, NULL, 1, 'platform:support:passwordpolicy:page', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1230, '读操作', 3, 1229, 1, 1, 'platform:support:password_policy:read', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1231, '写操作', 3, 1229, 2, 1, 'platform:support:password_policy:write', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1232, '服务监控', 2, 1111, 4, 1, 'platform:support:server:page', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1233, '读操作', 3, 1232, 1, 1, 'platform:monitor_server:read', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1235, '查看缓存值', 3, 1133, 1, 1, 'platform:support:cache:value', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1236, '邮箱配置', 2, 1050, 1, 1, 'platform:support:emailconfig:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1237, '读操作', 3, 1236, 1, 1, 'platform:support:email_config:read', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1238, '写操作', 3, 1236, 2, 1, 'platform:support:email_config:write', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1239, '表单设计列表', 2, 1225, 1, 1, 'platform:support:form:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1240, '表单数据', 2, 1225, NULL, 1, 'platform:m240:page', NULL, 0, NULL, 1, 1, 0, 1, 1, sysdate(), NULL, NULL, 'platform'),
(1241, '应用监控', 2, 1111, 6, 1, 'platform:supprot:springbootadmin:page', NULL, 1, 'http://mcdull.io:9000', 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1242, '行政区域', 2, 1050, 7, 1, 'platform:support:area:page', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1243, '数据列表', 2, 1225, 3, 1, 'platform:support:form:page:m243', NULL, 0, NULL, 0, 0, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1244, '查询', 3, 1239, NULL, 1, 'platform:support:form:page', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1245, '新增', 3, 1239, NULL, 1, 'platform:support:form:add', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1246, '更新', 3, 1239, NULL, 1, 'platform:support:form:update', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1247, '删除', 3, 1239, NULL, 1, 'platform:support:form:delete', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1248, '保存设计', 3, 1226, NULL, 1, 'platform:support:form:designer', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1249, '发布', 3, 1239, NULL, 1, 'platform:support:form:publish', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1250, '新增', 3, 1243, NULL, 1, 'platform:support:form:record:add', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1251, '查询', 3, 1243, 2, 1, 'platform:support:form:record:list', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1252, '导出', 3, 1243, NULL, 1, 'platform:support:form:record:export', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1253, '删除', 3, 1243, NULL, 1, 'platform:support:form:record:delete', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1254, '更新', 3, 1243, NULL, 1, 'platform:support:form:record:update', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1297, '流程管理', 1, 0, 99, 1, 'platform:workflow:group', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1298, '流程定义', 2, 1297, 1, 1, 'platform:workflow:def:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1300, '预览', 3, 1193, NULL, 1, 'platform:support:file:preview', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1301, '服务端解压', 3, 1193, NULL, 1, 'platform:support:file:unzip', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1302, '任务查询', 3, 1193, NULL, 1, 'platform:support:file:task:query', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1303, '取消任务', 3, 1193, NULL, 1, 'platform:support:file:task:cancel', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'platform'),
(1400, '工作流中心', 1, 0, 98, 1, 'platform:workflow:center:group', NULL, 0, NULL, 1, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1401, '工作流概览', 2, 1400, 1, 1, 'platform:workflow:overview:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1402, '流程定义', 2, 1400, 2, 1, 'platform:workflow:center:definition:list', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1403, '流程设计器', 2, 1400, 3, 1, 'platform:workflow:center:definition:save', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1404, '流程实例', 2, 1400, 4, 1, 'platform:workflow:center:instance:list', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1405, '待办任务', 2, 1400, 5, 1, 'platform:workflow:center:task:handle', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1406, '历史任务', 2, 1400, 6, 1, 'platform:workflow:center:history:list', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform'),
(1407, '流程图', 2, 1400, 7, 1, 'platform:workflow:diagram:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), 1, NULL, 'platform');

-- 原 sys_role_menu 中对工作流中心(400-407)的授权同步至平台超级管理员
INSERT INTO `platform_role_menu` (`role_id`, `menu_id`, `created_time`) VALUES
(1, 1400, sysdate()),
(1, 1401, sysdate()),
(1, 1402, sysdate()),
(1, 1403, sysdate()),
(1, 1404, sysdate()),
(1, 1405, sysdate()),
(1, 1406, sysdate()),
(1, 1407, sysdate());

INSERT IGNORE INTO `platform_i18n_message`
(`id`, `scope`, `application_code`, `key_code`, `message_json`, `publish`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES
(20, 'frontend', 'platform', 'platform.menu.scheduler.page', '{"zh_CN":"定时任务管理","en_US":"Scheduled Tasks"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(21, 'frontend', 'platform', 'platform.scheduler.task.query', '{"zh_CN":"任务查询","en_US":"Query Tasks"}', 1, 1, sysdate(), NULL, NULL, 0, 0),
(22, 'frontend', 'platform', 'platform.scheduler.history.query', '{"zh_CN":"执行记录查询","en_US":"Query Execution History"}', 1, 1, sysdate(), NULL, NULL, 0, 0);

-- 租户业务菜单全局目录：平台侧 /api/platform/tenant/menu/tree 与登录菜单白名单
-- 均从 master 库 sys_menu 读取；与 tenant/ticket/v2.0.0_ticket.full.sql 中的菜单树
-- 保持相同 ID 与 application_code，保证平台勾选的菜单 ID 与租户库菜单一致。
-- 依赖 system/v2.0.0_system.full.sql 先创建 sys_menu（见 ORDER.txt）。
INSERT IGNORE INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES
(9000, 'Ticket 工单', 1, 0, 10, NULL, 'ticket:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9001, '员工服务门户', 1, 9000, 1, NULL, 'ticket:portal:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9002, '服务门户首页', 2, 9001, 1, NULL, 'ticket:portal:home:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9003, '服务目录', 2, 9001, 2, NULL, 'ticket:portal:catalog:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9004, '我的申请', 2, 9001, 3, NULL, 'ticket:portal:my-tickets:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9005, '待我审批', 2, 9001, 4, NULL, 'ticket:portal:approvals:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9010, '工单运营工作台', 1, 9000, 2, NULL, 'ticket:workspace:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9011, '运营总览', 2, 9010, 1, NULL, 'ticket:workspace:overview:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9012, '工单受理', 2, 9010, 2, NULL, 'ticket:workspace:tickets:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9013, '我的处理', 2, 9010, 3, NULL, 'ticket:workspace:processing:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9014, 'SLA 监控', 2, 9010, 4, NULL, 'ticket:workspace:sla:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9015, '团队运营', 2, 9010, 5, NULL, 'ticket:workspace:team:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9020, 'Ticket 管理', 1, 9000, 3, NULL, 'ticket:admin:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9021, '服务目录管理', 2, 9020, 1, NULL, 'ticket:admin:catalog:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9022, '工单类型', 2, 9020, 2, NULL, 'ticket:admin:type:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9023, '动态表单', 2, 9020, 3, NULL, 'ticket:admin:form:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9024, '审批配置', 2, 9020, 4, NULL, 'ticket:admin:approval:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9025, 'SLA 策略', 2, 9020, 5, NULL, 'ticket:admin:sla:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9026, '处理组', 2, 9020, 6, NULL, 'ticket:admin:group:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9030, '创建工单', 3, 9004, 1, 1, 'ticket:create', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9031, '查看详情', 3, 9004, 2, 1, 'ticket:read', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9032, '受理', 3, 9012, 1, 1, 'ticket:accept', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9033, '分派', 3, 9012, 2, 1, 'ticket:assign', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9034, '转派', 3, 9013, 1, 1, 'ticket:transfer', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9035, '处理', 3, 9013, 2, 1, 'ticket:handle', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9036, '评论', 3, 9004, 3, 1, 'ticket:comment', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9037, '确认解决', 3, 9004, 4, 1, 'ticket:confirm', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9038, '关闭', 3, 9012, 3, 1, 'ticket:close', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9039, '重开', 3, 9012, 4, 1, 'ticket:reopen', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9040, '审批处理', 3, 9005, 1, 1, 'ticket:approval', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9041, '运营查询', 3, 9011, 1, 1, 'ticket:workspace', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9042, '服务目录配置', 3, 9021, 1, 1, 'ticket:admin:catalog', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9043, '工单类型配置', 3, 9022, 1, 1, 'ticket:admin:type', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9044, '表单配置', 3, 9023, 1, 1, 'ticket:admin:form', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9045, '审批配置', 3, 9024, 1, 1, 'ticket:admin:approval', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9046, 'SLA 配置', 3, 9025, 1, 1, 'ticket:admin:sla', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket'),
(9047, '处理组配置', 3, 9026, 1, 1, 'ticket:admin:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'ticket');

INSERT IGNORE INTO sys_sql_log(`system`, `scope`, `version`, `script_name`, `applied_time`) VALUES ('administrator', 'master', 'v2.0.0', 'v2.0.0_administrator.full', NOW());
