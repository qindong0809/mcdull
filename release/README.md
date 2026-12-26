# 发布包（release）

本目录按版本组织 SQL 发布物。

## 目录职责

```text
release/
├─ v2.0.0/                                    # v2.0.0 版本发布包
│   ├─ tenant/
│   │   ├─ workflow/
│   │   │   ├─ v2.0.0_workflow.full.sql       # 全量：工作流系统 schema 快照（手工维护）
│   │   │   └─ v2.0.0_workflow_reset.sql      # 重置：删工作流业务表（危险，需配合 full.sql）
│   │   └─ ticket/
│   │       ├─ v2.0.0_ticket.full.sql         # 全量：工单系统 schema 快照（手工维护）
│   │       └─ v2.0.0_ticket_reset.sql        # 重置：删工单表（危险，需配合 full.sql）
│   └─ administrator/
│       ├─ v2.0.0_administrator.full.sql      # 全量：sys_* / blaze_* 业务系统与平台管理系统 schema 快照（手工维护）
│       └─ v2.0.0_administrator_reset.sql     # 重置：删业务系统与平台管理系统表（危险，需配合 full.sql）
├─ ORDER.txt                                 # 执行顺序
└─ CHECKSUMS.txt                             # 产物校验和
```

> 当前仓库不保留 `sql/` 历史增量目录；全新库直接执行对应脚本的 `*.full.sql`。
> 发布物按库分属：`administrator/` 脚本在 master（平台库）执行，含 `sys_*` / `blaze_*` 业务系统表与 `platform_*` 平台表；`tenant/` 下脚本由 `TenantInitExecutor` 在每个租户库（`tenant_{id}`）按开通应用执行。
> `sys_sql_log` 台账表在 master 库由 `v2.0.0_administrator.full.sql` 创建，在租户库由 `v2.0.0_workflow.full.sql` 以 `CREATE TABLE IF NOT EXISTS` 创建；其他模块全量脚本按 `INSERT IGNORE` 复用台账。

## 全量的维护规则（重要）

**全量不是历史增量脚本的拼接**，而是当前 schema 的干净快照：

- 每张表只有**一条最终 `CREATE TABLE`**，包含所有历史 ALTER 的结果。
- 后续变更表结构时，**直接修改全量脚本中该表的 `CREATE TABLE` 定义**（原位修改，不在末尾追加）。
- `sys_*` / `blaze_*` 业务系统表与 `platform_*` 平台表统一维护在 `administrator/v2.0.0_administrator.full.sql`，`tenant/` 下业务全量脚本不得再包含这些表。
- 禁止做法：
  - 禁止把增量脚本原文追加到全量文件末尾；
  - 禁止在全量里保留 `DROP TABLE`、`ALTER TABLE`、`SET @ddl`、`PREPARE` 等过程性语句。

## 使用方式

- **全新库**：master 库先执行 `administrator/v2.0.0_administrator.full.sql`；各租户库按开通应用执行 `tenant/workflow`、`tenant/ticket` 的 `*.full.sql`（详见 `ORDER.txt`）。
- **已有库重置（危险）**：按 `ORDER.txt` 中重置段落，对对应库先执行 `*_reset.sql`，再执行对应 `*.full.sql` 重建。
- 模块变更完成后同步更新 `CHECKSUMS.txt`。

## 台账

脚本末尾写 `sys_sql_log`，重复执行不会产生重复记录。查询已执行版本：

```sql
SELECT system, scope, version, script_name, applied_time
FROM sys_sql_log
ORDER BY system, version;
```

## 约定

- 历史版本全量按 Git Tag 归档，不在此目录逐版本堆积。
- `seed/dev_test` 类数据不进生产发布包。
