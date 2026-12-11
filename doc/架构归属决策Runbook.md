# 架构归属决策 Run Book

> 用途：每次新增类/包、重构归属、代码评审时，按本手册判定"代码放哪"。
> 适用上下文：`framework` 平台底座、各业务限界上下文（`workflow`/`blaze`/`focus`）、共享内核（`business-common`）。
> 配套规范：`AGENTS.md` 第四节"进 framework 前三问"、"代码归属三维判定"、"business-common 内部双区"。

---

## 0. 30 秒快速决策卡

问自己一句：**这是谁的概念？**

| 回答 | 落点 |
|---|---|
| "所有服务都得有，跟业务无关" | `framework` |
| "平台底座对外提供的能力" | `*-api`（如 `system-api`） |
| "某个业务域的理解" | 业务侧（`common.domain` 或各 `core`） |
| "不知道" | 停下——不要用 `business-common` 兜底 |

口诀：**framework 不认识业务；平台能力走 api 契约；业务语义留业务侧**。

---

## 1. 三步判定（完整版，按顺序，第一问是否决性的）

### 第一问：语义归属（否决性）

| 语义归属 | 放哪 | 判断特征 | 例子 |
|---|---|---|---|
| 技术机制 | `framework` | 与业务无关，删除业务后仍需要 | `Result`、异常基类、`@DynamicDateFormat`、`TenantDataSourceResolver` |
| 平台服务契约 | `*-api` | 平台底座对外暴露的能力，有实现方 | `AuditReportApi`、数据源描述符、调度契约 |
| 业务概念 | 业务侧 | 换个业务域就不适用 | `@AuditDescription`、业务枚举、area/user 语义 |

**铁律**：framework 出现任何业务名词（`AuditRecord{operator,bizType}`、`OrderStatus`）即违规——哪怕它只是个 record。

### 第二问：变更频率（层内组织，不越层）

稳定 / 易变只决定**同一层内部怎么分区**，不能成为越层理由。

- `framework` 内：只放稳定形状
- `business-common` 内：`infra`（稳定工具）/ `domain`（业务公共）
- 业务 `core` 内：易变业务规则正常存在

### 第三问：依赖范围（代码共享 vs 契约服务化）

| 使用方数量 | 方式 |
|---|---|
| 1 个模块 | 放该业务 `core`，不进公共层 |
| 2+ 且稳定 | 公共层共享代码 |
| 高频改动 + 3+ 模块 | 契约 + 服务化（Feign / 领域事件），禁止 compile 共享 |

---

## 2. `business-common` 专项准入（Shared Kernel）

### 五条准入（全部满足才放）

1. **2+ 独立业务模块真实使用**——有 import 证据，不是"将来可能用"
2. **无状态、无 Bean、无数据表**——否则是平台服务，归 `*-api` + core
3. **只依赖 framework**——可依赖 `base`/`json`/`api-web`/`spi`，绝不依赖业务 `api`/`core`/`starter`
4. **算法稳定、取值易变分离**——放稳定算法，易变 label/枚举值留业务侧
5. **改动影响可控**——改一次所有消费方都能接受

### 五条一票否决

| 情况 | 正确落点 |
|---|---|
| 只有 1 个模块用 | 下沉该业务 `core` |
| 有状态 / 有表 / 有管理界面 | `*-api` + 平台 `core` |
| 纯技术机制且所有服务都需要 | `framework` |
| 需要业务 DTO/Entity 才能工作 | 先轻量接口解耦，解耦不了不放 |
| 高频改动 + 3+ 模块依赖 | 契约 + 服务化 |

### 执行检查流程

1. **grep 真实 import**，列出消费方（不靠猜）
2. 过五条准入，任一不满足 → 停下
3. 过五条否决，命中 → 走对应落点
4. 放入后补 ArchUnit 守护规则

---

## 3. 典型案例库（先查案例，再决策）

| 案例 | 结论 | 理由 |
|---|---|---|
| `AuditRecord{operator,bizType}` 进 framework | ❌ | framework 认识"业务操作"，违反不认识业务铁律 |
| `@AuditDescription` 上移 framework | ❌ | 注解**定义**是共享稳定形状，留 `common.domain`；上移会让 framework 认识审计概念且加属性即全员发版 |
| audit 三件套（`Audit`/`@AuditDescription`/`AuditUtil`） | ✅ 留 `common.domain` | 稳定形状、多业务复用的转换工具链；注解定义共享、各业务 `*Audit` 快照类的 label 取值私有 |
| `AuditValueKind`（多选/表格/树形展示形态） | ✅ 留 `common.domain` | 描述"值以什么形状呈现"的稳定形状；不得镜像 `FormItemControlTypeEnum` 等前端控件枚举，否则 common 反向依赖业务 api |
| audit 上报契约 | `system-api` | 平台服务契约；业务侧用 `AuditUtil` **转换后**再上报，契约只传结果，不传描述规则；归集端在 `system-core` |
| fastjson2 放进 `framework-json` | ❌ | `framework-json` 是 Jackson 生态专用；BOM 管版本 + 显式声明即可 |
| `TenantTaskExecutor` 被业务注入 | 改 SPI 端口 | 业务依赖 `framework-spi` 端口，实现留 starter（已落地） |
| `core` 依赖 `framework-starter-*` | ❌ | enforcer 门禁拦截，改用 `api-*`/`core-*` |
| `ApplicationCode` / `InactiveEnum` 在 common | ✅ | 真跨业务、稳定 |
| `area` / `user` 在 common | ⚠️ | 当前单模块使用，应下沉；多业务接入后重新判定 |
| `audit` 三件套在 common | ✅ | 注解定义/接口/算法是跨业务共享的稳定形状；与 area/user 的单模块独占不同 |

---

## 4. 验证清单（放入后自检）

- [ ] `grep -r "com.xxx.YourClass" */pom.xml` 确认消费方数量与准入一致
- [ ] 该类不依赖任何业务 `api`/`core`/`starter`
- [ ] 若放 `common.infra`：不 import `common.domain`
- [ ] 若放 `framework`：不含任何业务名词、枚举值、label
- [ ] `mvn test` 架构测试通过（含 enforcer + ArchUnit）

---

## 5. 守护规则现状

| 规则 | 状态 |
|---|---|
| `core → framework-starter-*` 门禁 | ✅ 已落地（enforcer 3.5.0，5 个 core 启用） |
| framework 不认识业务 | ✅ ArchUnit（api 被动性、分层） |
| `common` 不依赖业务包 | ❌ 待补 |
| `common.infra` 不依赖 `common.domain` | ❌ 待补 |
| 聚合根事务边界 | ❌ 框架无法强制，靠评审 |

**风险提示**：未守护的规则靠自律维持，每次评审需人工检查。

---

## 6. 评审触发点

出现以下情况必须重跑本 Run Book：

- 新增业务模块
- 某能力从 1 个消费方扩展到 2+
- framework 准备引入带业务语义的类型
- 公共层类改动频率上升
- 跨服务调用出现共享表/共享实体
