-- Ticket V2.2 租户初始化全量脚本
-- 由 TenantInitExecutor 在 USE `tenant_{id}` 后按分号拆分执行；
-- 仅支持 -- / # 行注释，禁止块注释与 USE/CREATE DATABASE 语句。
-- 系统边界由 ApplicationCode 体系承载，所有表显式保留 tenant_id 但不设 application_code 列。

-- 1. 服务目录分类
create table `tk_service_category` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `category_code` varchar(64) not null comment '分类编码',
  `category_name` varchar(128) not null comment '分类名称',
  `parent_id` int not null default 0 comment '父级分类',
  `icon` varchar(128) default null,
  `sort` int not null default 0,
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_code` (`tenant_id`,`category_code`)
) comment='服务目录分类';

-- 2. 服务目录服务项
create table `tk_service_catalog` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `service_code` varchar(64) not null comment '服务编码',
  `service_name` varchar(128) not null comment '服务名称',
  `service_description` varchar(512) default null comment '服务描述',
  `icon` varchar(128) default null,
  `category_id` int not null comment '所属分类',
  `ticket_type_id` int not null comment '关联工单类型',
  `default_form_version_id` int default null comment '申请表单版本',
  `default_group_id` int default null comment '默认处理组',
  `default_sla_policy_id` int default null comment '默认SLA策略',
  `default_priority` tinyint default null comment '默认优先级(P1~P4)',
  `approval_required` tinyint(0) not null default 0 comment '是否需要审批',
  `allow_withdraw` tinyint(0) not null default 1 comment '是否允许申请人撤回',
  `application_instruction` text comment '申请说明',
  `required_materials` text comment '所需材料',
  `visibility_config` varchar(512) default null comment '可见范围',
  `sort` int not null default 0,
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_code` (`tenant_id`,`service_code`),
  key `idx_tenant_category` (`tenant_id`,`category_id`)
) comment='服务目录服务项';

-- 3. 工单主表
create table `tk_ticket` (
  `id` int not null auto_increment comment '主键',
  `ticket_no` varchar(64) not null comment '展示编号(TK-YYYYMMDD-XXXXXXXX)',
  `tenant_id` varchar(40) not null comment '租户ID(可信上下文注入,数据归属标识)',
  `service_id` int default null comment '服务项ID',
  `ticket_type_id` int not null comment '工单类型ID',
  `title` varchar(255) not null comment '工单标题',
  `description` text comment '工单描述',
  `priority` tinyint not null comment '优先级 P1~P4',
  `requester_id` int not null comment '申请人ID(可信上下文)',
  `requester_org_id` int default null comment '申请人组织ID',
  `status` varchar(32) not null comment '当前状态',
  `approval_status` varchar(32) default null comment '审批状态',
  `assignee_group_id` int default null comment '当前处理组',
  `assignee_id` int default null comment '当前处理人',
  `form_version_id` int not null comment '创建时表单版本ID(冻结)',
  `sla_policy_version_id` int default null comment 'SLA策略版本ID(冻结)',
  `sla_record_id` int default null comment 'SLA运行记录ID',
  `submitted_at` datetime default null comment '提交时间',
  `accepted_at` datetime default null comment '受理时间',
  `resolved_at` datetime default null comment '解决时间',
  `closed_at` datetime default null comment '关闭时间',
  `external_biz_type` varchar(64) default null comment '外部业务对象类型',
  `external_biz_id` varchar(64) default null comment '外部业务对象ID',
  `tags` varchar(512) default null comment '标签',
  `version` int not null default 0 comment '乐观锁版本号',
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`),
  unique key `uk_tenant_ticket_no` (`tenant_id`,`ticket_no`),
  key `idx_tenant_status` (`tenant_id`,`status`),
  key `idx_tenant_requester` (`tenant_id`,`requester_id`),
  key `idx_tenant_assignee` (`tenant_id`,`assignee_id`),
  key `idx_tenant_group` (`tenant_id`,`assignee_group_id`),
  key `idx_tenant_priority` (`tenant_id`,`priority`),
  key `idx_tenant_created` (`tenant_id`,`created_time`)
) comment='工单主表';

-- 4. 工单编号序列表
create table `tk_ticket_seq` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `seq_date` char(8) not null comment 'yyyyMMdd',
  `current_value` bigint not null default 0,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`),
  unique key `uk_tenant_date` (`tenant_id`,`seq_date`)
) comment='工单编号序列';

-- 5. 工单动态表单数据
create table `tk_ticket_form_data` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `form_version_id` int not null,
  `schema_snapshot` text not null comment '创建时表单Schema快照',
  `typed_data_json` json not null comment '按字段编码+类型存储的扩展值',
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_ticket` (`tenant_id`,`ticket_id`)
) comment='工单动态表单数据';

-- 6. 工单状态变更记录
create table `tk_ticket_status_transition` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `action` varchar(64) not null,
  `from_status` varchar(32) default null,
  `to_status` varchar(32) default null,
  `operator_type` varchar(32) not null comment 'USER/SYSTEM_TASK/AI_AGENT',
  `operator_id` varchar(64) not null,
  `reason` varchar(512) default null,
  `occurred_at` datetime not null,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_ticket_time` (`tenant_id`,`ticket_id`,`occurred_at`)
) comment='工单状态变更记录';

-- 7. SLA运行记录
create table `tk_ticket_sla_record` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `sla_policy_version_id` int not null,
  `sla_status` varchar(16) not null comment 'NORMAL/WARNING/BREACHED/PAUSED/COMPLETED',
  `response_deadline` datetime not null,
  `resolve_deadline` datetime not null,
  `first_response_at` datetime default null,
  `pause_intervals` json default null comment '暂停区间',
  `elapsed_minutes` bigint not null default 0 comment '累计有效耗时(自然时间)',
  `calc_basis` varchar(512) default null comment '计算依据说明',
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_ticket` (`tenant_id`,`ticket_id`),
  key `idx_tenant_sla_status` (`tenant_id`,`sla_status`)
) comment='SLA运行记录';

-- 8. 工单类型
create table `tk_ticket_type` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `code` varchar(64) not null, `name` varchar(128) not null,
  `approval_required` tinyint(0) not null default 0,
  `default_form_version_id` int default null,
  `default_group_id` int default null,
  `default_sla_policy_id` int default null,
  `sort` int not null default 0,
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_code` (`tenant_id`,`code`)
) comment='工单类型';

-- 9. 表单定义
create table `tk_ticket_form_definition` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `code` varchar(64) not null, `name` varchar(128) not null,
  `current_version` int not null default 0,
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_code` (`tenant_id`,`code`)
) comment='表单定义';

-- 10. 表单版本
create table `tk_ticket_form_version` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `definition_id` int not null,
  `version` int not null,
  `json_schema` text not null comment 'Formily JSON Schema',
  `status` varchar(16) not null comment 'DRAFT/PUBLISHED/OFFLINE',
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_def_version` (`tenant_id`,`definition_id`,`version`)
) comment='表单版本';

-- 11. 审批绑定
create table `tk_ticket_approval_binding` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `service_id` int default null, `ticket_type_id` int default null,
  `flow_code` varchar(128) not null comment 'warm-flow flowCode(ticket_xxx)',
  `flow_version` varchar(32) default null comment '绑定版本',
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_service` (`tenant_id`,`service_id`)
) comment='审批绑定';

-- 12. 审批实例关联
create table `tk_ticket_approval_ref` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `flow_instance_id` varchar(64) not null comment 'warm-flow审批实例ID',
  `approval_status` varchar(32) not null comment 'PENDING/APPROVED/REJECTED/CANCELLED',
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_ticket` (`tenant_id`,`ticket_id`),
  key `idx_tenant_instance` (`tenant_id`,`flow_instance_id`)
) comment='审批实例关联';

-- 13. SLA策略与版本
create table `tk_ticket_sla_policy` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `code` varchar(64) not null, `name` varchar(128) not null,
  `version` int not null,
  `service_id` int default null, `ticket_type_id` int default null,
  `priority` tinyint default null,
  `response_minutes` bigint not null comment '首次响应目标(自然时间)',
  `resolution_minutes` bigint not null comment '解决目标(自然时间)',
  `calendar_id` int default null comment '工作日历ID(预留扩展)',
  `calendar_mode` varchar(32) default 'NATURAL' comment 'NATURAL/WORKING(预留)',
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_code_version` (`tenant_id`,`code`,`version`)
) comment='SLA策略与版本';

-- 14. 处理组
create table `tk_ticket_group` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `group_code` varchar(64) not null, `group_name` varchar(128) not null,
  `description` varchar(512) default null,
  `manager_id` int default null comment '主管system用户ID',
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_code` (`tenant_id`,`group_code`)
) comment='处理组';

-- 15. 处理组成员
create table `tk_ticket_group_member` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `group_id` int not null, `user_id` int not null comment 'system用户ID',
  `member_role` varchar(32) default null comment '成员角色',
  `enabled` tinyint(0) not null default 1,
  `joined_at` datetime not null,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_group_user` (`tenant_id`,`group_id`,`user_id`)
) comment='处理组成员';

-- 16. 分派转派记录
create table `tk_ticket_assignment` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `action` varchar(32) not null comment 'ASSIGN/TRANSFER',
  `from_group_id` int default null, `from_assignee_id` int default null,
  `to_group_id` int default null, `to_assignee_id` int default null,
  `reason` varchar(512) default null,
  `operator_id` int not null, `occurred_at` datetime not null,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_ticket` (`tenant_id`,`ticket_id`)
) comment='分派转派记录';

-- 17. 评论与内部备注
create table `tk_ticket_comment` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `scope` varchar(16) not null comment 'PUBLIC/INTERNAL/SYSTEM',
  `content` text not null,
  `author_id` int not null,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_ticket_scope` (`tenant_id`,`ticket_id`,`scope`)
) comment='评论与内部备注';

-- 18. 附件关联
create table `tk_ticket_attachment` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int not null,
  `file_id` varchar(64) not null comment 'system文件服务文件ID',
  `purpose` varchar(32) default null comment 'DESCRIPTION/RESOLVE/EVIDENCE',
  `visibility` varchar(16) not null default 'PUBLIC' comment 'PUBLIC/INTERNAL',
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_ticket` (`tenant_id`,`ticket_id`)
) comment='附件关联';

-- 19. 集成任务台账
create table `tk_ticket_integration_task` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `ticket_id` int default null,
  `task_type` varchar(64) not null comment 'APPROVAL_START/NOTIFY/AUDIT_REPORT',
  `target_key` varchar(128) default null comment '幂等键/事件键',
  `status` varchar(16) not null comment 'FAILED/RETRYING/SUCCESS',
  `retry_count` int not null default 0,
  `error_message` varchar(512) default null,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_status` (`tenant_id`,`status`)
) comment='集成任务台账';

-- 20. 幂等表
create table `tk_ticket_idempotency` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `idempotency_key` varchar(128) not null comment '命令幂等键 或 审批回调 aggregateId+eventType',
  `command_type` varchar(64) not null,
  `result_json` json default null,
  `created_by` int not null,
  `created_time` datetime not null,
  `updated_by` int default null,
  `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0,
  `del_flag` tinyint(0) not null default 0,
  primary key (`id`), unique key `uk_tenant_key_cmd` (`tenant_id`,`idempotency_key`,`command_type`)
) comment='命令与回调幂等表';

-- 21. 知识文章
create table `tk_knowledge_article` (
  `id` int not null auto_increment,
  `tenant_id` varchar(40) not null,
  `title` varchar(255) not null, `content` text not null,
  `category_id` int default null, `tags` varchar(512) default null,
  `status` varchar(16) not null comment 'DRAFT/REVIEW/PUBLISHED/OFFLINE',
  `version` int not null default 1,
  `created_by` int not null, `created_time` datetime not null,
  `updated_by` int default null, `updated_time` datetime default null,
  `inactive` tinyint(0) not null default 0, `del_flag` tinyint(0) not null default 0,
  primary key (`id`), key `idx_tenant_status` (`tenant_id`,`status`)
) comment='知识文章';

INSERT IGNORE INTO sys_sql_log(`system`, `scope`, `version`, `script_name`, `applied_time`)
       VALUES ('ticket', 'tenant', 'v2.0.0', 'v2.0.0_ticket.full', NOW());
