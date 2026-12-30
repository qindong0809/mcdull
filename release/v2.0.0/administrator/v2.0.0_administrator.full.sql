-- ============================================================
-- v2.0.0 全量脚本 - administrator
-- 平台管理系统 schema 快照：sys_* / blaze_* 业务系统表与种子数据、
-- platform_* 平台表与种子数据，以及 master 库 sys_menu 租户业务菜单全局目录
-- 当前 schema 快照：每张表唯一 CREATE TABLE，后续变更直接改对应表定义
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

-- 业务系统表与种子数据（sys_* / blaze_*）

create table `sys_user` (
`id` int not null auto_increment comment '主键',
`login_name` varchar(30)  not null comment '登录帐号',
`login_pwd` varchar(255) not null comment '登录密码（BCrypt）',
`actual_name` varchar(30)  not null comment '用户名称',
`email` varchar(300)  not null comment 'email',
`gender` tinyint(1) not null default 0 comment '性别',
`phone` varchar(15)  null default null comment '手机号码',
`department_id` int(0) not null comment '部门id',
`administrator_flag` tinyint(0) not null default 0 comment '是否为超级管理员: 0 不是，1是',
`last_login_time` datetime default null comment '最近一次登录时间',
`last_password_modified_date` datetime default null comment '最近一次修改密码时间',
`used_password` varchar(5000) null default null comment '密码历史记录',
`remark` varchar(200)  null default null comment '备注',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`login_name_key` varchar(64) generated always as (case when `del_flag` = 0 then lower(`login_name`) else null end) stored comment '活跃账号唯一键：删除后置 NULL 允许同名重建，小写化统一大小写',
primary key (`id`),
unique key `uk_login_name_active` (`login_name_key`)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_unicode_ci comment='用户';

create table `sys_role`  (
`id` int not null auto_increment comment '主键',
`role_name` varchar(20)  not null comment '角色名称',
`role_code` varchar(500)  null default null comment '角色编码',
`remark` varchar(200)  null default null comment '角色描述',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree
) comment = '角色表';

create table `sys_department`  (
`id` int not null auto_increment comment '部门主键id',
`name` varchar(50) not null comment '部门名称',
`manager_id` int null default null comment '部门负责人id',
`parent_id` int not null default 0 comment '部门的父级id',
`sort` int(0) not null comment '部门排序',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree,
index `parent_id`(`parent_id`) using btree
) comment = '部门';

create table `sys_menu`  (

`id` int not null auto_increment comment '菜单id',
`menu_name` varchar(200)  not null comment '菜单名称',
`menu_type` int(0) not null comment '类型 1/目录 2/菜单 3/功能',
`parent_id` int not null comment '父菜单id',
`sort` int(0) null default null comment '显示顺序',
`perms_type` int(0) null default null comment '权限类型',
`code` text  null comment '后端权限字符串',
`context_menu_id` int null default null comment '功能点关联菜单id',
`frame_flag` tinyint(1) not null default 0 comment '是否为外链',
`frame_url` text  null comment '外链地址',
`cache_flag` tinyint(1) not null default 0 comment '是否缓存',
`visible_flag` tinyint(1) not null default 1 comment '显示状态',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
    `application_code` varchar(64) NOT NULL DEFAULT 'system' COMMENT '应用code（默认 system）',
primary key (`id`) using btree
)comment = '菜单表';

create table `sys_role_menu`  (
`id` int not null auto_increment comment '主键id',
`role_id` int not null comment '角色id',
`menu_id` int not null comment '菜单id',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree
)comment = '角色-菜单';

create table `sys_role_user`  (
`id` int not null auto_increment,
`role_id` int not null comment '角色id',
`user_id` int not null comment '用户id',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree
) comment = '角色用户';

create table `sys_role_data_scope`  (
`id` int not null auto_increment,
`data_scope_type` int(0) not null comment '数据范围id',
`view_type` int(0) not null comment '数据范围类型',
`role_id` int not null comment '角色id',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree
) comment = '角色的数据范围';

create table `sys_dict_key`  (
`id` int not null auto_increment,
`key_code` varchar(50) not null comment '编码',
`key_name` varchar(50) not null comment '名称',
`remark` varchar(500)  null default null comment '备注',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = '字段key';

create table `sys_dict_value`  (
`id` int not null auto_increment,
`dict_key_id` int not null,
`value_code` varchar(50)  not null comment '编码',
`value_name` varchar(50)  not null comment '名称',
`remark` varchar(500)  null default null comment '备注',
`sort` int(0) not null default 0 comment '排序',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
)comment = '字典的值';

create table `sys_config`  (
`id` int not null auto_increment comment '主键',
`config_name` varchar(255)  not null comment '参数名字',
`config_key` varchar(255)  not null comment '参数key',
`config_value` text  not null comment '参数值',
`remark` varchar(255)  null default null comment '备注',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = '系统配置';

create table `sys_file`  (
`id` int not null auto_increment comment '主键id',
`folder_type` int not null comment '文件夹类型',
`file_name` varchar(100) null default null comment '文件名称',
`file_size` int(0) null default null comment '文件大小',
`file_key` varchar(200)  not null comment '文件key，用于文件下载',
`file_type` varchar(50)  not null comment '文件类型',
`created_by` int not null comment '创建人',
`updated_by` int default null comment '更新人',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree,
unique index `uk_file_key`(`file_key`) using btree,
index `module_id_module_type`(`folder_type`) using btree,
index `module_type`(`folder_type`) using btree
) comment = '文件';

create table `sys_file_biz`  (
`id` int not null auto_increment comment '主键id',
`file_id` int not null comment '文件id',
`biz_id` int not null comment '业务id',
`biz_code` varchar(32) not null comment '业务类型',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = '文件与biz';

create table `sys_file_task`  (
`id` int not null auto_increment comment '主键id',
`task_no` varchar(64) not null comment '任务号',
`task_type` tinyint not null comment '任务类型：1解压',
`source_file_key` varchar(200) not null comment '源文件key',
`source_file_name` varchar(255) null default null comment '源文件名',
`source_size` bigint null default null comment '源文件大小',
`operator_id` int null default null comment '操作人id',
`tenant_id` int null default null comment '租户id',
`status` tinyint not null default 0 comment '0排队 1运行 2成功 3部分成功 4失败 5取消',
`stage` varchar(32) null default null comment '任务阶段',
`progress` int not null default 0 comment '进度百分比',
`total_entries` int not null default 0 comment '总条目数',
`processed_entries` int not null default 0 comment '已处理条目数',
`success_entries` int not null default 0 comment '成功条目数',
`failed_entries` int not null default 0 comment '失败条目数',
`options_json` text null comment '任务参数',
`result_json` text null comment '结果文件JSON',
`error_code` varchar(64) null default null comment '错误码',
`error_message` varchar(1000) null default null comment '错误信息',
`request_id` varchar(100) not null comment '幂等请求号',
`started_time` datetime null default null comment '开始时间',
`finished_time` datetime null default null comment '完成时间',
`expire_time` datetime null default null comment '过期时间',
`created_by` int not null comment '创建人',
`updated_by` int default null comment '更新人',
`inactive` tinyint not null default 0 comment '状态',
`del_flag` tinyint not null default 0 comment '删除标识',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree,
unique index `uk_file_task_request`(`request_id`) using btree,
index `idx_file_task_no`(`task_no`) using btree,
index `idx_file_task_status`(`status`) using btree
) comment = '文件任务中心';

create table `sys_file_task_entry`  (
`id` int not null auto_increment comment '主键id',
`task_id` int not null comment '任务id',
`source_path` varchar(500) not null comment '压缩包内路径',
`entry_size` bigint null default null comment '条目大小',
`status` tinyint not null comment '状态：1成功 4失败',
`target_file_key` varchar(200) null default null comment '结果文件key',
`error_message` varchar(1000) null default null comment '错误信息',
`created_by` int not null comment '创建人',
`updated_by` int default null comment '更新人',
`inactive` tinyint not null default 0 comment '状态',
`del_flag` tinyint not null default 0 comment '删除标识',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree,
index `idx_file_task_entry_task`(`task_id`) using btree
) comment = '文件任务条目';

create table `sys_folder`  (
`id` int not null auto_increment comment '主键id',
`name` varchar(50) not null comment '名称',
`parent_id` int not null default 0 comment '父级id',
`id_path` varchar(1024) not null comment 'id路径',
`sort` int(0) not null comment '排序',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree
) comment = '文件夹';

create table `sys_table_column`  (
`id` int not null auto_increment,
`user_id` int not null comment '用户id',
`table_id` int(0) not null comment '表格id',
`columns` text null comment '具体的表格列，存入的json',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
)  comment = '表格的自定义列存储';

create table `sys_change_log`  (
`id` int not null auto_increment comment '更新日志id',
`version` varchar(255) not null comment '版本',
`type` int(0) not null comment '更新类型:[1:特大版本功能更新;2:功能更新;3:bug修复]',
`publish_author` varchar(255) not null comment '发布人',
`public_date` date not null comment '发布日期',
`content` text not null comment '更新内容',
`link` text null comment '跳转链接',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree,
unique index `version_unique`(`version`) using btree
) comment = '系统更新日志';

create table `sys_feedback`  (
`id` int not null auto_increment comment '主键',
`code` varchar(512)  not null comment '编号',
`feedback_content` text  null comment '反馈内容',
`feedback_attachment` varchar(500)  null default null comment '反馈图片',
`user_id` int not null comment '创建人id',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = '意见反馈';

create table `sys_login_log`  (
`id` int(0) not null auto_increment comment '主键',
`login_name` varchar(512) not null comment '用户id',
`login_ip` varchar(1000)  null default null comment '用户ip',
`login_ip_region` varchar(1000)  null default null comment '用户ip地区',
`user_agent` text  null comment 'user-agent信息',
`login_result` int(0) not null comment '登录结果：0成功 1失败 2 退出',
`remark` varchar(2000)  null default null comment '备注',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
primary key (`id`) using btree,
index `customer_id`(`login_name`) using btree
) comment = '用户登录日志';

create table `sys_operate_log`  (
`id` int(0) not null auto_increment comment '主键',
`user_id` int not null comment '用户id',
`trace_id` varchar(50) null default null comment 'Trace ID',
`time_taken` int(0) null default null comment '耗时(ms)',
`module` varchar(50) null default null comment '操作模块',
`content` varchar(500) null default null comment '操作内容',
`url` varchar(100) null default null comment '请求路径',
`method` varchar(100) null default null comment '请求方法',
`param` varchar(4096) null comment '请求参数',
`ip` varchar(255) null default null comment '请求ip',
`ip_region` varchar(1000) null default null comment '请求ip地区',
`user_agent` text null comment '请求user-agent',
`success_flag` tinyint(0) null default null comment '请求结果 0失败 1成功',
`fail_reason` longtext null comment '失败原因',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
primary key (`id`) using btree
) comment = '操作记录';

create table `sys_serial_number`  (
`id` int not null auto_increment comment '主键',
`business_type` int not null comment '业务类型1/意见反馈 2/',
`format` varchar(50) null default null comment '格式[yyyy]表示年,[mm]标识月,[dd]表示日,[nnn]表示三位数字',
`step_random_range` int not null comment '步长随机数',
`remark` varchar(255) null default null comment '备注',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
)comment = '单号生成器定义表';

create table `sys_serial_number_record`  (
`id` int not null auto_increment comment '主键',
`serial_number_id` int(0) not null,
`record_date` datetime not null comment '记录日期',
`last_number` int not null default 0 comment '最后更新值',
`last_time` datetime(0) not null comment '最后更新时间',
`count` int(0) not null default 0 comment '更新次数',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = 'serial_number记录表';

create table `sys_password_policy`  (
`id` int not null auto_increment comment '主键',
`repeatable_password_number` int not null comment '与旧密码重复次数',
`failed_login_maximum_number` int not null comment '登录失败最大次数',
`failed_login_maximum_time` int not null comment '登录失败的时间（minute）',
`password_expired_period` int not null comment '密码过期时间（day）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = '密码配置';

create table `sys_login_locked`  (
`id` bigint(0) not null auto_increment comment '自增id',
`login_name` varchar(1000) null default null comment '登录名',
`login_fail_count` int(0) null default null comment '连续登录失败次数',
`lock_flag` tinyint(0) null default 0 comment '锁定状态:1锁定，0未锁定',
`login_lock_begin_time` datetime(0) null default null comment '连续登录失败锁定开始时间',
`login_lock_end_time` datetime(0) null default null comment '连续登录失败锁定结束时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment = '登录失败次数记录表';

create table `sys_email_send_history`  (
`id` int(0) not null auto_increment comment '主键',
`type` int(0) not null comment '类型',
`sent_to` varchar(1000) not null comment '发送对象',
`cc` varchar(1000) default null comment '抄送对象',
`title` varchar(500) not null comment '标题',
`content` varchar(4056) not null comment '内容',
`file_id_array` varchar(1000) default null comment '附件',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
primary key (`id`) using btree
) comment = 'email 发送历史';

create table `sys_info` (
`id` int(0) not null auto_increment comment '主键',
`email_host` varchar(128) not null comment '主机ip',
`email_port` varchar(128) not null comment '主机端口',
`email_username` varchar(128) not null comment '账户',
`email_password` varchar(128) not null comment '密码',
`email_from` varchar(128) not null comment '设置发送方,如：xx<postmaster@xxx.com>',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
)  comment='系统信息';

create table `sys_message`  (
`id` int(0) not null auto_increment comment '主键',
`message_type` smallint(0) not null comment '消息类型',
`receiver_user_id` bigint(0) not null comment '接收者用户id',
`data_id` varchar(500) null default '' comment '相关数据id',
`title` varchar(1000) not null comment '标题',
`content` text not null comment '内容',
`read_flag` tinyint(1) not null default 0 comment '是否已读',
`read_time` datetime(0) null default null comment '已读时间',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree,
index `idx_msg`(`message_type`, `receiver_user_id`) using btree
)comment = '通知消息';

create table `sys_form` (
`id` int auto_increment comment '主键',
`name` varchar(255) not null comment '表单名称',
`json_text` varchar(4056) default null comment '表单内容',
`publish` tinyint(0) not null default 0 comment '发布（true/false）',
`remark` varchar(512)  null default null comment '备注',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`)
) comment='表单信息';

create table `sys_form_item` (
`id` int auto_increment comment '主键',
`form_id` int not null comment '表单id',
`control_type` varchar(45) not null comment '控件类型 (input、textarea、select、radio、checkbox、date、time、datetime、number、file)',
`label` varchar(128) not null comment '显示名称',
`label_code` varchar(64) not null comment '显示名称code(业务唯一)',
`options` varchar(512) default null  comment '选项数组 select/radio/checkbox',
`required` tinyint(0) not null default 0 comment '必填标识（true、false）',
`order_number` int not null,
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment='表单输入项信息';

create table `sys_form_record` (
`id` int auto_increment comment '主键',
`form_id` int not null comment '表单id',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`) using btree
) comment='表单业务数据信息';

create table `sys_form_record_item` (
`id` int auto_increment comment '主键',
`form_id` int not null comment '表单id',
`form_item_id` int not null comment '表单项id',
`form_record_id` int not null comment '表单业务id',
`current_value` varchar(512) default null comment '当前值',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间',
primary key (`id`) using btree
) comment='表单业务数据输入项信息';

create table `sys_biz_audit` (
`id` int auto_increment comment '主键',
`trace_id` varchar(64) not null comment 'traceId',
`application_code` varchar(64) default null comment '应用编码（如 workflow / blaze）',
`catalog_code` varchar(64) not null comment '审计目录码',
`operation` int not null comment '动作 1/新增 2/更新 3/启用 4/停用 5/删除 ',
`biz_index` varchar(128) not null comment '操作索引',
`biz_id` int not null,
`comment` text default null,
`operator_id` int not null comment '操作人ID',
`operator` varchar(64) not null comment '操作人登录名快照',
`operation_time` datetime not null,
`ext` json default null,
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
primary key (`id`) using btree,
key `idx_catalog_code` (`catalog_code`) using btree
) comment='Biz Audit';

create table `sys_biz_audit_field` (
`id` int auto_increment,
`biz_audit_id` int not null,
`field_name` varchar(64) not null,
`sort_order` int not null,
`old_value` varchar(1024),
`new_value` varchar(1024),
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
primary key (`id`) using btree,
key `idx_biz_audit_id` (`biz_audit_id`) using btree
) comment='Biz Audit';

create table blaze_certificate_requirements (
`id` int auto_increment primary key,
`customer_id` int not null comment '所属公司',
`certificate_level` int not null comment '证书级别',
`specialty` int not null comment '专业',
`provinces_code` varchar(64) not null comment '单位所在省',
`city_code` varchar(64) not null comment '单位所在市',
`quantity` int not null comment '数量',
`title` int not null comment '职称 1/无 2/初级 3/中级 4/高级 5/不限',
`initial_or_transfer` int not null comment '初始/转注（1/无 2/初始 3/转注 4/其它）',
`certificate_status` int not null comment '证书状态（1/正常 2/不正常）',
`position_contract_price` decimal(10, 2) not null comment '职位合同价',
`other_costs` decimal(10, 2) not null comment '其他费用',
`actual_position_price` decimal(10, 2) not null comment '职位实际价',
`duration` int not null comment '期限（月）',
`bidding_exit` int not null comment '招标出场（1、可出场不招标 2、不出场可招标 3、出场招标 4、项目 5、资质 6、其它情况）',
`three_personnel` int not null comment '三类人员（1、无 2、有A证 3、有B证 4、有C证 5、可考A证 6、可考B证 7、可考C证 8、不考A证 9、不考B证 10、不考C证 11、其它）',
`social_security_requirement` int not null comment '社保要求（1、无社保 2、唯一社保可转 3、唯一社保可停 4、国企社保非唯一 5、私企社保非唯一 ）',
`position_source` int not null comment '职位来源（1、企业直签 2、同行中介）',
`position_title` varchar(255) not null comment '职位标题',
`remarks` text comment '备注',
`responsible_user_id` int not null comment '负责人',
`approve` tinyint(0) not null default 0 comment '审批状态',
`approve_remarks` varchar(32) comment '审批备注',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间'
) comment='证书需求表';

create table `blaze_talent` (
`id` int auto_increment primary key,
`name` varchar(255) not null comment '姓名',
`id_number` varchar(18) not null unique comment '身份证号',
`contact_number` varchar(15) not null comment '联系电话',
`work_unit_type` int not null comment '工作单位性质 1、私企 2、国企 3、其它',
`social_security_status` int  not null comment '社保状态 1、无社保 2、唯一社保可转 3、唯一社保可停 4、国企社保非唯一 5、私企社保非唯一 ',
`provinces_code` varchar(64) not null comment '社保所在省',
`city_code` varchar(64) not null comment '社保所在市',
`gender` int not null comment '性别 0、未知 1、男 2、女 9、不明',
`title` varchar(100) not null comment '职称 1/无 2/初级 3/中级 4/高级 5/不限',
`responsible_user_id` int not null comment '负责人',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间'
) comment='人才表';

create table blaze_talent_certificate (
`id` int auto_increment primary key,
`talent_id` int not null comment '所属人才',
`certificate_level` int not null comment '证书级别',
`specialty` int not null comment '专业',
`provinces_code` varchar(64) not null comment '发证所在省',
`city_code` varchar(64) not null comment '发证所在市',
`title` int not null comment '职称 1/无 2/初级 3/中级 4/高级 5/不限',
`initial_or_transfer` int not null comment '初始/转注（1/无 2/初始 3/转注 4/其它）',
`certificate_status` int not null comment '证书状态（1/正常 2/不正常）',
`position_contract_price` decimal(10, 2) not null comment '证书合同价',
`other_costs` decimal(10, 2) not null comment '其他费用',
`actual_position_price` decimal(10, 2) not null comment '证书实际价',
`duration` int not null comment '期限（月）',
`bidding_exit` int not null comment '招标出场（1、可出场不招标 2、不出场可招标 3、出场招标 4、项目 5、资质 6、其它情况）',
`three_personnel` int not null comment '三类人员（1、无 2、有A证 3、有B证 4、有C证 5、可考A证 6、可考B证 7、可考C证 8、不考A证 9、不考B证 10、不考C证 11、其它）',
`social_security_requirement` int not null comment '社保要求（1、无社保 2、唯一社保可转 3、唯一社保可停 4、国企社保非唯一 5、私企社保非唯一 ）',
`position_source` int not null comment '证书来源（1、企业直签 2、同行中介）',
`position_title` varchar(255) not null comment '证书标题',
`remarks` text comment '备注',
`responsible_user_id` int not null comment '负责人',
`approve` tinyint(0) not null default 0 comment '审批状态',
`approve_remarks` varchar(32) comment '审批备注',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
`created_time` datetime not null comment '创建时间',
`updated_time` datetime default null comment '更新时间'
) comment='人才证书需求';

create table blaze_order (
`id` int auto_increment primary key,
`order_no` varchar(32) null default null comment '订单号',
`talent_cert_id` int not null comment '所属人才证书',
`customer_cert_id` int not null comment '所属企业证书',
`responsible_user_id` int not null comment '负责人',
`contract_time` datetime not null comment '合同时间',
`start_date` datetime default null comment '开始时间',
`end_date` datetime default null comment '结束时间',
`approve` tinyint(0) not null default 0 comment '审批状态',
`approve_remarks` varchar(32) comment '审批备注',
`remarks` text comment '备注',
`first_is_talent` tinyint(0) not null default 0 comment 'true/人才 false/企业',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）'
) comment='订单合同';

create table `sys_user_config` (
`id` int not null auto_increment comment '主键',
`user_id` int not null comment 'user id',
`language` varchar(16)  not null default 'zh_CN' comment '语言:zh_CN/en_US',
`date_format` varchar(32)  null default null comment '日期显示格式:yyyy-MM-dd',
`timezone` varchar(32)  null default null comment '日期显示格式:Asia/Shanghai',
`append_timezone_style` tinyint(0) not null default 0 comment 'eg: 2025-03-21 15:52:55(+08:00)',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`)
)  comment='用户个性化配置';

create table `blaze_order_detail` (
`id` int not null auto_increment comment '主键',
`blaze_order_id` int not null comment 'blaze order id',
`is_talent` tinyint(0) not null default 0 comment 'true/人才 false/企业',
`operation_time` datetime not null comment '操作时间',
`price` decimal(10, 2) not null comment '金额',
`remarks` text comment '备注',
`responsible_user_id` int not null comment '负责人',
`approve` tinyint(0) not null default 0 comment '审批状态',
`approve_remarks` varchar(32) comment '审批备注',
`created_by` int not null comment '创建人',
`created_time` datetime not null comment '创建时间',
`updated_by` int default null comment '更新人',
`updated_time` datetime default null comment '更新时间',
`inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
`del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
primary key (`id`)
)  comment='订单流水';

create table `sys_user_filter` (
  `id` int not null auto_increment comment '主键',
  `user_id` int not null comment 'user id',
  `role_id` int NOT NULL,
  `category_code` varchar(512) NOT NULL,
  `sub_category_code` varchar(512) DEFAULT NULL,
  `filter_title` varchar(512) NOT NULL,
  `filter_content` text DEFAULT NULL comment 'json str',
  `created_by` int not null comment '创建人',
  `created_time` datetime not null comment '创建时间',
  `updated_by` int default null comment '更新人',
  `updated_time` datetime default null comment '更新时间',
  `inactive` tinyint(0) not null default 0 comment '状态（true/已失活 false/未失活）',
  `del_flag` tinyint(0) not null default 0 comment '删除标识（true/已删除 false/未删除）',
  primary key (`id`)
)  comment='用户表格过滤记录';

INSERT INTO `sys_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `gender`, `phone`, `department_id`, `administrator_flag`, `last_login_time`, `last_password_modified_date`, `used_password`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (1, 'admin', '$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq', 'Terry', '1@sina.com', 0, '13800000000', 1, 1, null, null, null, '超级管理员', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `gender`, `phone`, `department_id`, `administrator_flag`, `last_login_time`, `last_password_modified_date`, `used_password`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (2, 'dev', '$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq', '王大锤', '1@sina.com', 0, '13800000000', 1, 0, null, null, null, '普通用户', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `gender`, `phone`, `department_id`, `administrator_flag`, `last_login_time`, `last_password_modified_date`, `used_password`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (3, 'blaze', '$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq', '演示账号（只读）', '1@sina.com', 0, '13800000000', 1, 0, null, null, null, '只读用户', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `gender`, `phone`, `department_id`, `administrator_flag`, `last_login_time`, `last_password_modified_date`, `used_password`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (4, 'zhaoming', '$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq', '赵敏', '1@sina.com', 0, '13800000000', 1, 0, null, null, null, '普通用户', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `gender`, `phone`, `department_id`, `administrator_flag`, `last_login_time`, `last_password_modified_date`, `used_password`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (5, 'qiangang', '$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq', '钱刚', '1@sina.com', 0, '13800000000', 1, 0, null, null, null, '普通用户', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_user` (`id`, `login_name`, `login_pwd`, `actual_name`, `email`, `gender`, `phone`, `department_id`, `administrator_flag`, `last_login_time`, `last_password_modified_date`, `used_password`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (6, 'sunli', '$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq', '孙丽', '1@sina.com', 0, '13800000000', 1, 0, null, null, null, '普通用户', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (1, '系统管理员', 'sys_admin', '管理员', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (3, '运维管理员', 'devops_admin', '管理员', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (4, 'HR', 'hr', '人事', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `remark`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (5, '访客', 'visitor', '只读', 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_department` (`id`, `name`, `manager_id`, `parent_id`, `sort`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (1, '四方合创', 1, 0, 1, 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_department` (`id`, `name`, `manager_id`, `parent_id`, `sort`, `created_by`, `created_time`, `updated_by`, `updated_time`, `inactive`, `del_flag`) VALUES (2, '四川壹把火工程咨询有限公司', 1, 1, 1, 0, sysdate(), 0, sysdate(), 0, 0);
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (45, '部门用户', 1, 0, 3, NULL, 'system:employee:group', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (46, '部门用户', 2, 45, 1, NULL, 'system:employee:department:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (85, '读操作', 3, 46, 1, 1, 'system:department:read', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (86, '写操作', 3, 46, 1, 1, 'system:department:write', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (91, '写操作', 3, 46, NULL, 1, 'system:user:write', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (76, '角色管理', 2, 45, 2, NULL, 'system:employee:role:page', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (97, '写操作', 3, 76, NULL, 1, 'system:role:write', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (92, '导出', 3, 46, 3, 1, 'system:user:export', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_menu` (`id`, `menu_name`, `menu_type`, `parent_id`, `sort`, `perms_type`, `code`, `context_menu_id`, `frame_flag`, `frame_url`, `cache_flag`, `visible_flag`, `inactive`, `del_flag`, `created_by`, `created_time`, `updated_by`, `updated_time`, `application_code`) VALUES (95, '重置密码', 3, 46, NULL, 1, 'system:user:password:reset', NULL, 0, NULL, 0, 1, 0, 0, 1, sysdate(), NULL, NULL, 'system');
INSERT INTO `sys_role_user` (`role_id`, `user_id`, `created_time`) VALUES (3, 5, sysdate());
INSERT INTO `sys_dict_key` (`id`, `key_code`, `key_name`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (2, 'IN_ACTIVE', '失活标识', 'true/停用 false/启用 ', 0, sysdate(), sysdate());
INSERT INTO `sys_dict_key` (`id`, `key_code`, `key_name`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (3, 'CUSTOMER_TYPE', '客户类型', ' ', 0, sysdate(), sysdate());
INSERT INTO `sys_dict_value` (`id`, `dict_key_id`, `value_code`, `value_name`, `remark`, `sort`, `del_flag`, `created_time`, `updated_time`) VALUES (4, 2, 'false', '启用', '', 1, 0, sysdate(), sysdate());
INSERT INTO `sys_dict_value` (`id`, `dict_key_id`, `value_code`, `value_name`, `remark`, `sort`, `del_flag`, `created_time`, `updated_time`) VALUES (5, 2, 'true', '停用', '', 1, 0, sysdate(), sysdate());
INSERT INTO `sys_dict_value` (`id`, `dict_key_id`, `value_code`, `value_name`, `remark`, `sort`, `del_flag`, `created_time`, `updated_time`) VALUES (6, 3, '1', '私企', '', 1, 0, sysdate(), sysdate());
INSERT INTO `sys_dict_value` (`id`, `dict_key_id`, `value_code`, `value_name`, `remark`, `sort`, `del_flag`, `created_time`, `updated_time`) VALUES (7, 3, '2', '国企', '', 1, 0, sysdate(), sysdate());
INSERT INTO `sys_dict_value` (`id`, `dict_key_id`, `value_code`, `value_name`, `remark`, `sort`, `del_flag`, `created_time`, `updated_time`) VALUES (8, 3, '3', '同行中介', '', 1, 0, sysdate(), sysdate());
INSERT INTO `sys_dict_value` (`id`, `dict_key_id`, `value_code`, `value_name`, `remark`, `sort`, `del_flag`, `created_time`, `updated_time`) VALUES (9, 3, '4', '资质公司', '', 1, 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '登录验证码', 'login-captcha', 'yes', 'yes/启用 no/不启用', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '系统名称', 'system-name', 'xxx系统', '用于重置密码占位符', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '域名名称', 'domain-name', 'http://mcdull.io:8081', 'email 链接', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '文件域名', 'file-domain-name', 'http://localhost:8090', '图片文件访问', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '重置密码邮件标题', 'forget-password-email-title', '密码重置请求', '', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '重置密码链接有效期（分钟）', 'forget-password-timeout', '5', '链接有效期', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '是否记录操作请求日志', 'log-operation-request', 'yes', 'yes/启用 no/不启用', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '设置定时任务（数据库备份）', 'task-database-backup', '0 0 */2 * * ?', '比如：*/2 * * * *（每2分钟）空则不启用', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '新增用户Email通知', 'create-account-email', '欢迎加入，您的账号为：{}，初始密码请联系管理员，登录系统后及时修改密码。', '空则不通知', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '新增用户Email自动生成PDF', 'create-account-email-build-pdf', 'yes', 'yes/启用 no/不启用', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '设置账号初始默认密码', 'init-account-password', '123456', '建议五位数以上', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '首次登录自动发送消息通用文案', 'first-login-send-message', '您好！为了确保您的账户安全，请定期更新您的密码，如果有任何疑问，请及时与我们联系。', '站内信', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '密码过期后提醒文案', 'expired-password-reminder', '您的密码于{}已过期，请尽快修改密码。', '站内信', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '密码过期后提醒频次', 'expired-password-reminder-frequency', '1', '1/一次 2/每次 0/从不', 0, sysdate(), sysdate());
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (null, '导出后自动存储', 'export-auto-storage', 'yes', 'yes/启用 no/不启用', 0, sysdate(), sysdate());
INSERT INTO `sys_change_log` (`id`, `version`, `type`, `publish_author`, `public_date`, `content`, `link`, `del_flag`, `created_time`, `updated_time`) VALUES (1, 'v1.0.0', 1, '王大锤', sysdate(), 'v1.0.0 版本正式上线，内容如下：\n\n1.【新增】增加用户姓名查询\n\n2.【新增】增加文件预览组件\n\n3.【新增】新增四级菜单\n', '', 0, sysdate(), sysdate());
INSERT INTO `sys_change_log` (`id`, `version`, `type`, `publish_author`, `public_date`, `content`, `link`, `del_flag`, `created_time`, `updated_time`) VALUES (2, 'v1.0.1', 2, '王大锤', sysdate(), 'v1.0.1 版本正式更新上线，更新内容如下：\n\n1.【新增】增加用户姓名查询\n\n2.【新增】增加文件预览组件\n\n3.【新增】新增四级菜单\n', '', 0, sysdate(), sysdate());
INSERT INTO `sys_change_log` (`id`, `version`, `type`, `publish_author`, `public_date`, `content`, `link`, `del_flag`, `created_time`, `updated_time`) VALUES (3, 'v1.0.2', 3, '王大锤', sysdate(), 'v1.0.2 版本bug修复，更新内容如下：\n\n1.【新增】增加用户姓名查询\n\n2.【新增】增加文件预览组件\n\n3.【新增】新增四级菜单\n', '', 0, sysdate(), sysdate());
INSERT INTO `sys_serial_number` (`id`, `business_type`, `format`, `step_random_range`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (1, 1, 'FDBK.{yyyy}{mm}{dd}{nnnnn}', 1, 'FDBK.20201101321', 0, sysdate(), sysdate());
INSERT INTO `sys_serial_number` (`id`, `business_type`, `format`, `step_random_range`, `remark`, `del_flag`, `created_time`, `updated_time`) VALUES (2, 2, 'OD{yyyy}{mm}{dd}{nnnnn}', 1, 'OD20201101321', 0, sysdate(), sysdate());
INSERT INTO `sys_password_policy` (`id`, `repeatable_password_number`, `failed_login_maximum_number`, `failed_login_maximum_time`, `password_expired_period`, `del_flag`, `created_time`, `updated_time`) VALUES (1, 3, 5, 10, 30, 0, sysdate(), sysdate());
INSERT INTO `sys_info` (`id`, `email_host`, `email_port`, `email_username`, `email_password`, `email_from`, `del_flag`, `created_time`, `updated_time`) VALUES (1, 'smtp.163.com', '25', 'postmaster@163.com', 'postmaster', 'postmaster', 0, sysdate(), sysdate());


-- 平台管理系统表与种子数据（platform_*）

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
    `is_shared`        tinyint(1)   not null default 0 comment '是否共享库：1=供 ROW 行隔离租户共用 0=独立库(默认)',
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

-- Ticket 业务菜单目录（application_code='ticket'，code 以 ticket: 开头）：
-- 平台侧 /api/platform/tenant/menu/tree 与登录菜单白名单均从 master 库 sys_menu 读取。
-- sys_menu 由本脚本前文创建。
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
