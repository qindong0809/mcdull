# AI Agent 搭建方案（操作语义解释助手）

> 目的：解决业务系统日益复杂、操作人员不熟悉流程逻辑的问题。由 AI Agent 在**当前用户可见范围内**解释操作与字段的作用、影响，并画出流程图。
>
> 核心思路：**对业务开发者无感**——从前端界面呈现出发定义 Schema，上线前由 Schema 生成知识库，运行期 Agent 只读知识库解惑。Knowledge Base 是唯一事实源，文档漂移问题从根上消失。
>
> 状态：方案已确认（Schema 驱动 + 构建期知识库 + 运行期检索）。输入端来源待定但不影响主链路。
> 归属对齐（与 `doc/工单系统详细设计方案.md` 决策 2.4 统一）：Agent 运行时归属 `mcdull-support/mcdull-assistant`（非 `mcdull-business/mcdull-business-agent`），与 `mcdull-ai` / `mcdull-agent` 两个学习 demo 隔离；应用身份 `assistant`、权限前缀 `assistant:`、路径 `/assistant/**`，单栈 Spring AI。

---

## 一、需求边界与已确认决策

| 维度 | 决策 | 说明 |
|---|---|---|
| 面向对象 | 操作人员（内部用户） | 复用 Sa-Token 后台用户体系 |
| 核心诉求 | 解释界面操作/字段的作用与影响，画流程图 | 降低流程逻辑学习成本 |
| 开发体验 | **对业务开发者无感** | 不要求写注解、不要求改现有代码 |
| 出发点 | 前端界面呈现 | 从「用户看到什么」反推「点了会怎样、影响哪些数据、波及其他哪些页面」 |
| 知识来源 | 构建期由 Schema 生成的知识库 | 不直接读源码、不维护独立操作文档 |
| 模型策略 | Ollama 本地 `qwen2.5:7b-instruct-q4_K_M` | 只做基于片段的解释，不做跨文件推理 |
| 技术栈 | Java / Spring AI 单栈 | 与 Spring Boot 3.5.16 对齐 |

本需求涉及 **Schema 知识上下文**（结构化关系 + 语义片段）与 **用户权限上下文**（可见性标签）两个上下文，交互方式为：构建期把 Schema 固化成带权限标签的双模知识库，运行期按权限过滤检索，Agent 只消费检索结果。

### 三步主链路

```
① 定义 Schema（前端界面 → 后端逻辑 → 数据影响 → 其他页面影响）
② 上线前：Schema → 知识库
③ 使用时：Agent 读取知识库解惑
```

---

## 二、Schema 定义（核心契约，固定）

Schema 是整个方案的锚点，与输入端来源解耦——无论数据从前端仓库扫描、OpenAPI 导出、还是人工表格导入，产出都是同一份 Schema，后续链路不变。

### 2.1 血缘链模型（核心）

「关键/核心」与「核心影响逻辑」**都是界面视角**——后端逻辑只是血缘链中的转换环节，不独立成上下文。Schema 的锚点是「用户看到什么、看到的东西怎么互相影响」，要把下面这条链串成可检索的闭环：

```
A界面.a字段（输入）
    → 绑定的 API + 后端逻辑
        → 影响数据表 b 列
            → b 列映射到 B界面/C界面 的字段（输出）
```

即起点和终点都是**界面字段**，中间经过后端逻辑与数据落点。这既不是纯界面联动（`v-if`/`computed`），也不是纯数据表共享索引，而是**字段级端到端血缘**。

### 2.2 Schema 结构

```json
{
  "schemaVersion": "1.0",
  "build": {
    "commit": "abc123",
    "generatedAt": "2026-12-10T10:00:00Z"
  },
  "pages": [{
    "id": "order:list",
    "route": "/order/list",
    "title": "订单列表",
    "requiredPermission": "blaze:order:read",
    "elements": [{
      "id": "order:list:reason",
      "page": "order:list",
      "kind": "field",
      "io": "input",
      "label": "取消原因",
      "hint": "取消后不可恢复",
      "visibleTo": ["OPERATOR"],
      "uiRole": {
        "isFormField": true,
        "isRequired": true,
        "isListColumn": false,
        "isFilterCondition": false,
        "hasHint": true,
        "referencedByPages": 1
      },
      "outbound": [{
        "api": "POST /api/blaze/order/cancel",
        "mapsTo": "$.reason",
        "backendEffect": "写入订单取消原因，并变更订单状态字段",
        "confidence": "inferred",
        "affects": [{
          "table": "blaze_order",
          "column": "cancel_reason",
          "entity": "BlazeOrderEntity"
        }, {
          "table": "blaze_order",
          "column": "status",
          "entity": "BlazeOrderEntity"
        }]
      }]
    }]
  }, {
    "id": "order:detail",
    "route": "/order/detail",
    "title": "订单详情",
    "requiredPermission": "blaze:order:read",
    "elements": [{
      "id": "order:detail:cancelReason",
      "page": "order:detail",
      "kind": "field",
      "io": "output",
      "label": "取消原因",
      "visibleTo": ["OPERATOR"],
      "source": [{
        "table": "blaze_order",
        "column": "cancel_reason",
        "readByApi": "GET /api/blaze/order/detail",
        "confidence": "certain"
      }]
    }]
  }],
  "unmappedDataRefs": [{
    "table": "blaze_order",
    "column": "status",
    "uiConsumers": []
  }]
}
```

**链条走法**：从 A 界面 `reason`（`io: input` + `outbound.affects`）拿到数据落点，再反查所有 `source` 指向同一 `table.column` 的元素，得到「b 字段在 B 界面、C 界面有」。

**断链显式表达**：`unmappedDataRefs` 记录「被写但未映射到任何界面元素」的数据落点，`uiConsumers: []` 表示确实没有界面消费。这区分了「查不到」与「确实没有」，Agent 可明确回答「该字段影响订单状态，但当前无界面直接展示」，而不是含糊其辞或编造界面。

### 2.3 字段职责

| 层级 | 字段 | 作用 | 对应需求点 |
|---|---|---|---|
| `pages` | `route` / `title` / `requiredPermission` | 界面身份与可见门槛 | 从前端界面出发 |
| `elements` | `kind` / `label` / `hint` | **界面呈现语义**，回答「这是什么、干嘛的」 | 解释操作/字段作用 |
| `elements` | `io` | 字段在界面是输入还是输出 | 决定「我能不能改这个字段」 |
| `elements` | `visibleTo` | 权限标签，运行期过滤依据 | 当前用户可见范围 |
| `uiRole` | `isFormField` / `isListColumn` / `referencedByPages` 等 | **客观结构指标**，回答「是否关键/核心」 | 关键/核心字段判定 |
| `outbound` | `api` / `mapsTo` / `backendEffect` / `affects` | 输入字段 → 后端逻辑 → 数据落点 | 字段经后端影响了什么 |
| `source` | `table` / `column` / `readByApi` | 输出字段的数据来源 | b 字段在哪个界面有 |
| `unmappedDataRefs` | `uiConsumers: []` | 被写但无界面消费的数据落点 | 区分「查不到」与「确实没有」 |
| `confidence` | `certain` / `inferred` | 该条逻辑的可验证程度 | 区分事实与推断 |

### 2.4 设计原则

- **Schema 是唯一契约**：知识库、检索、流程图全部由它派生，不引入第二份事实源。
- **呈现语义优先**：`label` / `hint` 直接取自界面文案，是「无感」能拿到的最贴近业务的语义。
- **关键性是客观指标**：不写 `isCore: true` 这类主观值，用 `uiRole` 的结构特征（表单必填、列表主列、被多少界面引用）让 Agent 有据可查地回答。
- **影响逻辑是确定性计算**：构建期按共享 `table.column` 反查 `source`，串出字段级血缘，不依赖模型推断。
- **置信度显式化**：界面文案和字段映射为 `certain`，跨界面血缘与后端逻辑为 `inferred`；Agent 必须区分「确定的数据关联」与「从代码推断的逻辑」。
- **权限标签内联**：`visibleTo` 随 Schema 进入知识库元数据，运行期作为召回过滤条件。

### 2.5 已知能力边界

`backendEffect`（后端逻辑如何影响字段）的精确内容——比如「为什么改 status 同时会改 cancel_reason」——项目主流是 `LambdaQueryWrapper` 运行时拼装 + warm-flow 第三方 ORM，静态分析拿不全。处理方式：

- 能提取的写入 `backendEffect` 并标 `confidence: inferred`
- 提取不到的只保留 `affects` 数据落点，由 Agent 明确说「该字段的数据影响已知，业务规则未收录」
- **诚实的缺失比编造的完整更可信**

---

## 三、知识库生成（构建期，固定）

### 3.1 双模知识库

知识库不是单一向量库，而是双模：

| 组件 | 内容 | 用途 |
|---|---|---|
| `schema.json` | 原始结构化关系（页面/元素/`outbound`/`source` 血缘链） | 精确查询与血缘链遍历 |
| `segments/` | 每个元素渲染成的自然语言片段 + embedding | 语义召回「作用是什么」 |
| `manifest.json` | schema 版本、权限标签清单、校验和 | 版本绑定与一致性校验 |

**为什么双模**：「作用」靠语义检索，`label`/`hint` 的自然语言描述足够；「改了会影响哪些界面字段」靠 `outbound.affects` 与 `source` 反向索引串出的血缘链——纯向量检索做不到精确的关系遍历。

### 3.2 生成流程

```mermaid
flowchart LR
    S[Schema] --> N[渲染自然语言片段]
    S --> V[向量化]
    N --> KB[(知识库<br/>schema + segments + manifest)]
    V --> KB
    KB --> M[绑定 commit hash<br/>写入 manifest]
```

- 触发时机：**上线前**，CI 流水线一次性生成，与代码版本绑定。
- 一致性校验：manifest 记录 `commit` 与校验和，运行期加载时校验，防止知识库与代码版本错配。
- 输入可插拔：Schema 从哪来不影响本阶段（见第五节）。

---

## 四、Agent 检索与权限投影（运行期，固定）

### 4.1 运行链路

```mermaid
flowchart LR
    Q[用户提问] --> I[意图路由<br/>规则优先，模型兜底]
    I --> F[注入权限过滤条件]
    F --> R[混合检索<br/>向量召回 + 血缘链遍历]
    KB[(知识库)] --> R
    R --> E[证据组装<br/>附来源字段]
    E --> L[Ollama 基于片段解释]
    L --> O[回答 + 确定性流程图 + 证据]
```

### 4.2 意图路由（规则优先，模型兜底）

三类提问对应三种检索策略，不用模型自由判断路径：

| 意图 | 典型问法 | 检索策略 |
|---|---|---|
| 字段作用 | 「这个字段干嘛的」 | 向量召回单元素片段 |
| 正向影响 | 「改 A 会影响什么」 | `outbound.affects` → 反查 `source` 正查 |
| 反向定位 | 「哪个界面有 b 字段」 | `table.column` → `source` 反查 |

7B 模型意图识别不稳，先用关键词/规则路由，命中不了再让模型兜底；路由失败时退化为向量召回，而非猜测链路径。

### 4.3 四个决定可信度的关键点

1. **权限过滤在召回阶段**：作为向量库 metadata filter，不能检索后再删。否则无权内容可能通过血缘链遍历间接进入 LLM 上下文。
2. **血缘链全程权限截断**：起点元素、中间 API、终点元素三者均需可见，任一不可见则整条链不进入上下文——只过滤起点会让无权终点经链路泄露。
3. **混合检索分工**：向量负责「这个字段干嘛的」，血缘链遍历负责「改了会影响哪些界面字段」——后者按共享 `table.column` 反查 `source` 得出，必须是确定性计算，不能让模型推断。
4. **流程图确定性渲染**：从血缘链（输入元素 → API → 数据落点 → 输出元素）生成 Mermaid 骨架，模型只润色文字，保证流程图与 Schema 严格一致。

### 4.4 证据溯源与多轮泄露防护

- **证据溯源**：每个解释片段附来源（页面 `id`、字段 `id`、`label`/`hint` 原文、`confidence`），回答末尾列出「依据：X 界面的 Y 字段提示 + Z 接口参数映射」。让操作人员能核对，而不是空口结论。
- **多轮推理泄露防护**：单次召回过滤不等于整体安全——用户可连续问 A、B、C 拼出无权信息。对高敏字段限制跨轮次展开，会话上下文只保留当前问题命中的片段，不累积历史命中结果。

### 4.5 模块归属与关键类

| 组件 | 落点 | 归属理由 |
|---|---|---|
| 语义片段渲染 / 知识库构建器 | `mcdull-devtools` | 构建期工具，运行时用不到，禁止被业务依赖 |
| Agent 运行时 | `mcdull-support/mcdull-assistant` | 按工单方案决策 2.4 统一归属，独立 AI 微服务，与学习 demo 隔离 |
| `PermissionProjector` | domain（领域服务） | 按 `visibleTo` 投影可见片段，血缘链三者均可见才放行 |
| `SemanticCardRegistry` | domain（领域服务） | 加载知识库，`assertVisible()` 拒绝越权命中 |
| `IntentRouter` | domain（领域服务） | 规则优先路由三类意图，模型兜底 |
| `AgentExplainApplicationService` | application | 编排：路由 → 权限投影 → 混合检索 → 证据组装 → 调模型 |
| `OllamaAgentConfig` | infrastructure | 装配 `ChatClient` + Advisor 链 |
| `FlowChartRenderer` | infrastructure | 从血缘链渲染 Mermaid（输入元素 → API → 数据落点 → 输出元素），非模型编造 |
| `AgentExplainController` | web.controller | `@Valid` 入参 + SSE 流式输出 + 业务异常映射 |

模块结构（遵循现有四段式，首期无对外 Feign 契约，不建 starter）：

```
mcdull-support/mcdull-assistant/
├── assistant-api/        DTO / VO / 枚举 / *ApiDef，被动契约（ArchUnit 强制无 Bean）
├── assistant-core/       domain / model / web（controller/service/config，16 条适用 ArchUnit，无 DB 不声明 layerChecks）
└── assistant-bootstrap/  启动类 + application.yml
```

包名沿用 `io.gitee.dqcer.mcdull.assistant.*`；首期已落地工单处理建议契约（`AssistantAdviceApiDef`），后续按本节扩展 Schema 知识库与 `PermissionProjector`。`mcdull-ai`（`/ai/*`）与 `mcdull-agent`（LangChain4j / 6080）保持学习 demo 定位，不参与生产、不接入网关。

---

## 五、输入端来源（可插拔，待定）

> 本节不影响第二至四节。无论采用哪种来源，产出都是同一份 Schema。

### 5.1 现状事实（已核实）

| 能力 | 现状 | 对来源方案的影响 |
|---|---|---|
| 前端页面源码 | **不在本仓库**，在独立仓库 `mcdull-vue3`（README.md:638） | 「页面」起点需前端仓库接入 |
| API 清单与出入参 | Knife4j/OpenAPI 已集成，`@Operation` 覆盖 59+ Controller，VO/DTO 普遍有 `@Schema` | 可导出 `openapi.json`，无感可提取 |
| Entity→表/字段 | `@TableName` 77+ 处、`@TableField` 普遍 | 数据落点无感可提取 |
| API→数据影响 | 主流 `LambdaQueryWrapper`（291+ 处，运行时拼装），仅 4 个 XML mapper，warm-flow 走第三方 ORM | 精确字段级血缘无感拿不到，靠出入参 schema 启发式推断 |
| 权限 → 页面 | `MenuEntity.code` 是权限标识（如 `system:menu:write`），非前端路由 path | 需前端仓库提供路由与权限标识的绑定 |
| 运行时操作流量 | 无 APM / OpenTelemetry / e2e，自研 TraceId 只做日志串联 | 真实影响面无运行时数据，只能从共享数据字段推导潜在影响面 |
| 页面→API 映射 | 本仓库无映射，前端仓库待查 | 需前端仓库扫描 request 封装 |

### 5.2 来源方案对比

| 方案 | 做法 | 自动化程度 | 前置条件 |
|---|---|---|---|
| A | 前端仓库 + 后端 OpenAPI 联合静态分析 | 高（页面/API/字段结构自动） | 前端仓库纳入构建流水线 |
| B | 仅后端 OpenAPI + Entity 推导 | 中（只有 API→数据半张图） | 无，但缺页面起点与影响面 |
| C | 运行时埋点 / APM 采集真实操作流量 | 高（真实影响面） | 需引入采集能力，冷启动无数据 |
| D | 人工维护 Schema | 低 | 无，但会产生新的漂移 |

### 5.3 待确认

- 前端仓库 `mcdull-vue3` 是否可纳入构建流水线？
- 是否允许引入运行时埋点/APM 以补充真实影响面？
- 若两者都不具备，是否接受「半张图」先上线，再逐步补全？

> 明确取舍：无感换来的代价是**只能解释界面呈现语义与数据关联，解释不了产品决策语义**。对操作人员「这个字段干嘛的、改了会影响哪」这类问题，已覆盖大部分场景。

---

## 六、硬约束与反模式

### 6.1 架构守护（ArchUnit 零容忍）

规则库位于 `mcdull-framework-enforcer/ArchitectureEnforcer.java`，新模块必须声明同类架构测试：

- Controller 不得被任何层访问；仅 Service/Manager 可调用 Mapper
- `api` 不得依赖 `core`/`starter`，不得含 `@Component` 类
- `starter` 只能被 `bootstrap` 引用
- DTO/VO/Entity/Enum 命名与包位置规则
- 禁止标准输出流、禁止泛型异常

### 6.2 硬约束

- **权限可见性是第一约束**：无权看到的内容必须在召回阶段过滤，血缘链起点/中间/终点任一不可见即整条截断
- **多轮泄露防护**：会话上下文不累积历史命中片段，高敏字段禁止跨轮展开
- **回答必须附证据**：解释附来源字段与 `confidence`，不输出无依据结论
- **对开发者无感**：不新增注解、不改现有业务代码；Schema 由外部产物推导
- **Schema 是唯一契约**：知识库、检索、流程图全部由它派生
- **血缘链确定性计算**：构建期按共享 `table.column` 反查 `source` 串出血缘链，不让模型推断
- **事务边界**：一个 `@Transactional` 只改一个聚合根；查询解释场景不写业务库
- **网关**：现网已存在 `/api/assistant/**` → `lb://assistant-bootstrap` 路由（详见 `mcdull-support/mcdull-gateway/src/main/resources/application.yml`），`no-auth` 不放行；全局 `response-timeout: 30000` 会截断 SSE，需单独放宽；沿用 `RequestRateLimiter` 限流
- **会话记忆**：首期 `InMemoryChatMemory` 按 `userId` 分区，上线前替换 Redis/JDBC 持久化

### 6.3 反模式清单

| 反模式 | 后果 | 正确做法 |
|---|---|---|
| 运行时直接把源码喂给 LLM | 权限泄露 + 7B 幻觉误导 | 构建期生成知识库，运行期只检索 |
| 要求业务开发者写语义注解 | 违背无感约束，注解漂移 | 从界面/OpenAPI/Entity 等已有产物推导 |
| 维护独立操作文档 | 必然漂移 | Schema → 知识库单一事实源 |
| 权限靠 Prompt 约束 | 形同虚设 | 召回阶段 metadata filter + domain 投影 |
| 让 7B 模型凭空画流程图 | 结构错误、不可信 | 血缘链确定性渲染 Mermaid |
| 把主观「核心字段」标签写进 Schema | 判定因人而异、随业务变化漂移 | 用 `uiRole` 客观结构指标 |
| 检索后再过滤无权内容 | 无权内容经血缘链进入上下文 | 过滤前置到召回阶段，链路全程截断 |
| 只过滤血缘链起点 | 无权终点经链路泄露 | 起点/中间 API/终点三者均校验可见 |
| 把 `inferred` 逻辑说成事实 | 误导操作人员 | 显式标注 `confidence`，分层表述 |
| 回答不附来源 | 无法核对，错误难发现 | 附页面/字段 ID 与提示词原文 |
| 连续追问拼凑无权信息 | 多轮推理泄露 | 上下文不累积历史命中，高敏字段禁跨轮展开 |
| 查不到就编造界面归属 | 误导操作人员 | `uiConsumers: []` 明确回答「无界面展示」 |
| 一个事务包住整个 Agent run | 长事务、锁竞争 | 查询解释场景不写业务库 |
| 双栈（Spring AI + LangChain4j）并存 | 概念分裂、双份适配成本 | 单栈收敛到 Spring AI |
| 首期引入 Python 运行时 | 部署与协作成本上升，收益不足 | 纯 Java 闭环，触发条件满足再评估 |

---

## 七、落地顺序与验证标准

| 步骤 | 内容 | 验证标准 |
|---|---|---|
| 1 | 定稿 Schema（第二、三节契约） | 四个需求点均有字段落点 |
| 2 | 实现知识库构建器（devtools） | Schema 变更后续建，manifest 版本与 commit 绑定 |
| 3 | 建 agent 模块骨架 + 接入 ArchUnit | `mvn -pl mcdull-support/mcdull-assistant/assistant-core test` 通过全部守护规则 |
| 4 | 实现 `PermissionProjector` 与召回过滤 | 单测覆盖无权操作/字段在召回阶段被排除 |
| 5 | 接入 Ollama + 血缘链生成流程图 | 解释基于片段，流程图与 Schema 严格一致 |
| 6 | 建立黄金问题集（见 7.1） | 20–30 个典型问题全部通过 |
| 7 | 补网关路由与限流 | 未登录 401、超频 429、SSE 不被超时截断 |
| 8 | 确定输入端来源（第五节） | 按确认方案接入，产出符合 Schema |
| 9 | 会话记忆持久化替换（上线前） | 多实例共享会话，重启不丢 |

### 7.1 黄金问题集（AI 系统质量基线）

定义 20–30 个典型问题 + 预期答案，每次 Schema 或知识库变更后跑回归，判断「改好了还是改坏了」。必须覆盖：

| 类别 | 示例问题 | 校验点 |
|---|---|---|
| 字段作用 | 「取消原因字段干嘛的」 | 基于 label/hint，附证据 |
| 正向影响 | 「改取消原因会影响哪些界面」 | 血缘链正查，含 `confidence` |
| 反向定位 | 「订单状态在哪些界面展示」 | 反查 `source`，不漏不编 |
| 断链 | 「状态字段影响什么界面」 | 无消费时明确说「无界面展示」 |
| 权限 | 无权字段提问 | 召回阶段被过滤，回答中不含该字段 |
| 多轮 | 连续追问敏感字段 | 不跨轮累积，不拼出无权信息 |

黄金问题集随 Schema 版本一起纳入 Git 管理，与 manifest 的 commit 绑定。

---

## 八、后续演进触发条件

仅在出现下列信号时重新评估方案（当前不实施）：

- `segments` 规模大到关键词检索不准 → 引入 VectorStore/Embedding（spring-ai-bom 已就绪）
- 需要真实后端逻辑而非 `inferred` 推断 → 引入运行时埋点/APM，回填 `backendEffect` 并升格为 `certain`
- 需要多 Agent 协作框架 → 评估 Python 智能服务，经 MCP/HTTP 契约接入
- 需要 Agent 执行写操作 → 引入 Temporal/Process Flow 编排与补偿机制，单独授权
