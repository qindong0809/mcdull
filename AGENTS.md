# AGENTS.md — mcdull 项目 AI 协作规约

> 本文件给 AI coding agent（Cursor / Copilot / Trae / Codeium / 等）读。
> 目的：防止 AI 在生成代码时违反项目架构约定、依赖边界、技术选型。

---

## 一、项目身份

- **名称**：mcdull — 企业级 Spring Cloud 微服务开发框架
- **技术栈**：Java 17 / Spring Boot 3.5.16 / Spring Cloud / Maven 多模块
- **根 groupId**：`io.gitee.dqcer`
- **包根前缀**：`io.gitee.dqcer.mcdull.*`
- **数据库**：MySQL（Sa-Token 会话持久化 Redis）
- **服务发现**：Nacos（**仅注册中心，不做配置中心**）
- **配置来源**：application.yml + 环境变量（SPRING_PROFILES_ACTIVE 必须显式注入，缺失即启动失败）
- **架构守护**：ArchUnit（`mcdull-framework-enforcer`），零容忍，违规即构建失败

---

## 二、🧭 全局架构图

### 顶层模块与依赖方向（完整版，基于 Maven pom.xml 真实 compile scope 依赖）

```mermaid
graph TB
    %% ============================================================
    %% 📦 最底层：零内部依赖的原子模块
    %% ============================================================
    subgraph "📦 framework 原子层（零内部 compile 依赖）"
        direction LR
        deps[framework-dependencies<br>BOM]
        spi[framework-spi<br>SPI 窄接口<br>TenantDataSourceResolver 等]
        base[framework-base<br>Result/异常/实体基类/常量]
        json[framework-json<br>JSON/时区工具]
        enforcer[framework-enforcer<br>ArchUnit 规则库<br>test scope 被各模块引用]
    end

    %% ============================================================
    %% 🟡 framework-cores — 有行为的核心库（介于 api 和 starter 之间）
    %% ============================================================
    subgraph "🟡 framework-cores（有行为，被 starter 消费）"
        core_mysql["framework-core-mysql<br>SwitchableDataSource<br>（动态路由数据源代理）"]
    end

    %% ============================================================
    %% 🔵 framework-apis — 全部被动契约层（无 Bean，只放类型）
    %% ============================================================
    subgraph "🔵 framework-apis（被动契约，全部 provided scope）"
        direction LR
        api_feign[api-feign]
        api_oss[api-oss]
        api_flow[api-flow]
        api_scheduler[api-scheduler<br>McdullScheduledTask 接口]
        api_tag[api-tag]
        api_security[api-security]
        api_redis[api-redis]
        api_web["api-web<br>依赖 api-redis + spi + base"]
    end

    %% ============================================================
    %% 🟢 framework-starters — 有 Bean，注册运行时能力
    %% ============================================================
    subgraph "🟢 framework-starters（有 Bean，bootstrap 才能引）"
        direction LR
        st_nacos["starter-nacos<br>仅服务发现<br>零内部依赖"]
        st_web["starter-web<br>依赖 api-web + base + spi<br>i18n/Locale 入口"]
        st_mysql["starter-mysql<br>依赖 core-mysql + spi<br>租户路由拦截器"]
        st_feign["starter-feign<br>依赖 api-feign + spi"]
        st_security["starter-security<br>依赖 api-security + spi"]
        st_redis["starter-redis<br>依赖 api-redis + json"]
        st_scheduler["starter-scheduler<br>依赖 api-scheduler + base + spi"]
        st_flow["starter-flow<br>依赖 api-flow"]
        st_tag["starter-tag<br>依赖 api-tag + spi"]
        st_oss["starter-oss<br>依赖 api-oss"]
        st_doc[starter-doc]
        st_monitor[starter-monitor]
        st_mongo[starter-mongodb]
        st_integration[starter-integration]
    end

    %% ============================================================
    %% 🔴 business-common — 跨业务复用（禁止依赖 business-*）
    %% ============================================================
    subgraph "🔴 business-common（跨业务复用）"
        common["business-common<br>审计/Excel/PDF/DB工具<br>user/AREA/DUMP"]
    end

    %% ============================================================
    %% 🟣 business-system — 唯一权威数据源来源
    %% ============================================================
    subgraph "🟣 business-system（唯一权威）"
        direction TB
        sys_api["system-api<br>全部 provided scope<br>无内部 compile 依赖"]
        sys_starter["system-starter<br>compile: 仅 system-api<br>provided: base + api-feign + api-redis + spi"]
        sys_core["system-core<br>compile: system-api + business-common<br>+ framework-api-web/flow/scheduler/oss/redis/security<br>+ framework-spi + framework-core-mysql<br>+ framework-json + starter-doc<br>test: framework-enforcer"]
        sys_boot["system-bootstrap<br>compile: 10 个 framework-starters<br>（nacos/web/mysql/redis/oss<br>+ flow/scheduler/security/tag/monitor）"]
    end

    %% ============================================================
    %% 🟠 其他业务模块（workflow / blaze / focus / demo / ticket）
    %% ============================================================
    subgraph "🟠 其他业务模块（workflow/blaze/focus/demo/ticket）"
        direction TB
        other_api[xxx-api<br>被动契约]
        other_starter[xxx-starter<br>可选 Feign 适配器]
        other_core["xxx-core<br>例: workflow-core<br>compile: starter-web<br>+ business-common + api-tag<br>+ starter-mysql + api-scheduler<br>+ starter-doc"]
        other_boot["xxx-bootstrap<br>compile: system-starter<br>+ 各自需要的 framework-starters"]
    end

    %% ============================================================
    %% 🟤 support — 运行支撑
    %% ============================================================
    subgraph "🟤 mcdull-support（运行支撑）"
        gateway["gateway<br>compile: starter-tag + starter-nacos<br>+ base + starter-monitor"]
        monitor[monitor-server<br>Spring Boot Admin]
        ai_agent["mcdull-agent<br>LangChain4j AI 演示"]
        ai_demo["mcdull-ai<br>LangChain4j + Temporal 演示"]
        assistant["mcdull-assistant<br>AI 助手服务（assistant-core / assistant-bootstrap）"]
    end

    %% ============================================================
    %% ⚪ devtools — 研发工具
    %% ============================================================
    subgraph "⚪ mcdull-devtools（研发工具）"
        notify[devtools-notify]
        portal[devtools-portal]
    end

    %% ============================================================
    %% 🎯 内部依赖边（全部来自 pom.xml compile scope）
    %% ============================================================

    %% framework-core-mysql 依赖
    base --> core_mysql
    spi --> core_mysql

    %% framework-apis 依赖
    base --> api_security
    base --> api_web
    api_redis --> api_web
    spi --> api_web

    %% framework-starters 依赖自己对应的 api + 公共层
    base --> st_web
    spi --> st_web
    api_web --> st_web

    core_mysql --> st_mysql
    spi --> st_mysql

    api_feign --> st_feign
    spi --> st_feign

    api_security --> st_security
    spi --> st_security

    api_redis --> st_redis
    json --> st_redis

    api_scheduler --> st_scheduler
    base --> st_scheduler
    spi --> st_scheduler

    api_flow --> st_flow
    api_tag --> st_tag
    spi --> st_tag
    api_oss --> st_oss

    %% business-common 依赖（只能依赖 framework）
    base --> common
    json --> common
    api_web --> common

    %% system 内部四段式依赖
    sys_api --> sys_starter
    sys_api --> sys_core
    common --> sys_core
    api_web --> sys_core
    api_flow --> sys_core
    api_scheduler --> sys_core
    api_oss --> sys_core
    api_redis --> sys_core
    api_security --> sys_core
    spi --> sys_core
    core_mysql --> sys_core
    json --> sys_core
    sys_starter -- "provided scope<br>不传递运行时 Bean" --> sys_core

    sys_core --> sys_boot
    st_nacos --> sys_boot
    st_web --> sys_boot
    st_mysql --> sys_boot
    st_redis --> sys_boot
    st_oss --> sys_boot
    st_flow --> sys_boot
    st_scheduler --> sys_boot
    st_security --> sys_boot
    st_tag --> sys_boot
    st_monitor --> sys_boot

    %% 其他业务模块
    sys_starter -- "compile: 所有其他业务<br>bootstrap 都依赖 system-starter<br>获取租户数据源 Feign 适配器" --> other_boot
    other_api --> other_core
    st_web --> other_core
    st_mysql --> other_core
    common --> other_core
    sys_starter -- "Feign 远程调用" --> sys_boot

    other_core --> other_boot
    st_nacos --> other_boot
    st_web --> other_boot
    st_mysql --> other_boot

    %% support
    st_tag --> gateway
    st_nacos --> gateway
    base --> gateway
    st_monitor --> gateway

    %% ============================================================
    %% 🏁 样式
    %% ============================================================
    classDef atomic fill:#e1e1e1,stroke:#666,stroke-width:2px
    classDef cores fill:#fff4cc,stroke:#d4a600,stroke-width:2px
    classDef apis fill:#cce5ff,stroke:#004080,stroke-width:2px
    classDef starters fill:#d4edda,stroke:#155724,stroke-width:2px
    classDef common fill:#f8d7da,stroke:#721c24,stroke-width:2px
    classDef system fill:#dae1f8,stroke:#3d3d91,stroke-width:3px
    classDef other fill:#ffe4b5,stroke:#a0522d,stroke-width:2px
    classDef support fill:#d4d4d4,stroke:#555,stroke-width:2px
    classDef devtools fill:#fff,stroke:#aaa,stroke-width:2px,stroke-dasharray:5 5

    class deps,spi,base,json,enforcer atomic
    class core_mysql cores
    class api_feign,api_oss,api_flow,api_scheduler,api_tag,api_security,api_redis,api_web apis
    class st_nacos,st_web,st_mysql,st_feign,st_security,st_redis,st_scheduler,st_flow,st_tag,st_oss,st_doc,st_monitor,st_mongo,st_integration starters
    class common common
    class sys_api,sys_starter,sys_core,sys_boot system
    class other_api,other_starter,other_core,other_boot other
    class gateway,monitor,ai_agent,ai_demo,assistant support
    class notify,portal devtools
```

---

#### 依赖方向三铁律

| 铁律 | 说明 | ArchUnit 守护 |
|------|------|---------------|
| `framework` ← `business-common` ← `business` | framework 不认识业务，common 只能依赖 framework，业务依赖 common + framework | ✅ `apiDependencyRules` / `layerChecks` |
| api **无 Bean** | 所有 framework-api / 业务 xxx-api 模块**禁止** `@Component` / `@Service` / `@Configuration` | ✅ `apiMustBePassiveRule` |
| starter **只被 bootstrap 引** | starter 有 Bean，不能被 core/api 依赖；只能被各服务的 bootstrap 引入 | ✅ `starterOnlyUsedByBootstrapRule` |

#### framework starter vs api 职责分离

| 层 | 模块命名 | 放什么 | scope |
|----|---------|--------|-------|
| **api** | `framework-api-xxx` | 接口定义、DTO、枚举 | 业务模块 compile 依赖 api 契约；starter 里通常 provided 再次依赖 api |
| **starter** | `framework-starter-xxx` | 自动装配、Bean 注册、运行时实现 | bootstrap compile 依赖 starter 获取 Bean；core 不依赖 starter |

#### system-starter 的特殊地位

system-starter **是唯一跨业务共享的 starter**：所有业务 bootstrap 都依赖它来获取：
- `TenantDataSourceFeignResolver`（租户数据源远程适配器）
- `SchedulerDataSourceFeignResolver`（调度库数据源远程适配器）
- `SystemRemoteAutoConfiguration`（system 远程自动装配）

但 system-starter 自己**不携带运行时依赖**——它的 framework 依赖全是 provided，由各 bootstrap 引入的 framework-starters 来提供。

### 业务模块四段式（每个业务模块都长这样）

```
mcdull-business-{module}/
│
├── {module}-api/          ← 契约层（完全被动！无 Spring Bean）
│   └── 包: io.gitee.dqcer.mcdull.{module}.api
│   └── 放: *Api 契约接口、DTO、VO、枚举、常量、fallback 类型
│   └── 谁能依赖: 本模块 core/starter、其他模块 core
│
├── {module}-starter/      ← 远程接入适配（可选，有 Bean）
│   └── 包: io.gitee.dqcer.mcdull.{module}.starter
│   └── 放: Enable*FeignClients、SPI 适配器、AutoConfiguration、META-INF/spring/...imports
│   └── 谁能依赖: 只有 bootstrap（其他业务服务的启动入口）
│
├── {module}-core/         ← 业务实现
│   └── 包: io.gitee.dqcer.mcdull.{module}.core
│   └── 放: Controller → Service → Manager → Mapper、Entity
│   └── 谁能依赖: 只有本模块 bootstrap
│
└── {module}-bootstrap/    ← 启动入口
    └── 包: io.gitee.dqcer.mcdull.{module}（最顶层）
    └── 放: @SpringBootApplication 启动类、application.yml、logback-spring.xml
    └── 谁能依赖: 无
```

---

## 三、🏗️ 专题架构

### SaaS 多租户架构

> 唯一切库入口在 `starter-mysql`。数据源来源**只有** system 服务（唯一权威）。`DynamicContextHolder` 严格 LIFO 栈，**业务代码禁止 push/poll/clear**。

#### 路由模式三态

| 模式 | 设置方 | Master 兜底 | 切库 |
|------|--------|------------|------|
| `OFF` | resolver.enabled()=false | ✅ 允许 | ❌ 不切 |
| `METADATA` | system-bootstrap 默认（元数据服务） | ✅ 允许 | ❌ 不切 |
| `TENANT` | 其他业务服务 | ❌ **禁止**，fail-closed | ✅ 严格 LIFO |

#### 唯一切库入口（框架强制收敛）

| 场景 | 唯一入口 | 非法方式 |
|------|---------|---------|
| HTTP 请求 | `DynamicDatasourceInterceptor`（HandlerInterceptor preHandle） | ❌ Controller 里手动 push/poll |
| 后台任务 | `TenantTaskExecutor.execute(appCode, action)` | ❌ Job 里手动切库 |
| @Async 线程 | `DataSourceContextPropagator`（AsyncContextPropagator SPI） | ❌ 线程里自己 push |

#### 请求侧 15 步链路（简述）

```
client → session(UserContextHolder)
  → DynamicDatasourceInterceptor
    ③ 取 header tid（空/非法 → 403）
    ⑤ masterGuard（TENANT 模式禁止本地 master）
    ⑦ resolverProvider.orderedStream()
      → 业务服务远程 TenantDataSourceFeignResolver
    ⑧ SPI 一次完成「授权校验」+「数据源解析」（TenantRoutingDecision record）
    ⑨ DataSourceBuilder 按 key=tenant_N ensureDataSource → DynamicContextHolder.push
    ⑫ SwitchableDataSource.getConnection() 时 lookup DynamicContextHolder.peek()
    ⑮ afterCompletion LIFO poll
```

#### MyBatis-Plus 透明切库

`TenantLineInnerInterceptor` 仅对 `TENANT_TABLES`（8 张 workflow 表：`flow_definition`、`flow_node`、`flow_skip`、`flow_instance`、`flow_task`、`flow_his_task`、`flow_user`、`flow_event_outbox`）追加 `WHERE tenant_id = ?`。**其他表不追加**——由数据源路由天然隔离。

#### 后台任务侧

`TenantTaskExecutor` 按 `applicationCode` 批量发现可用租户，遍历受控切库执行。SPI 方法 `resolveForTasks()` 专为此设计——任务无用户身份，不做授权判断。`TABLE_NOT_FOUND` 异常跳过不上报。

#### @Async 线程传递

`DataSourceContextPropagator`（AsyncContextPropagator SPI）被 starter-web 收集，子线程自动继承 DynamicContextHolder 路由栈。

#### 关键文件

| 文件 | 职责 |
|------|------|
| `starter-mysql/.../DynamicDatasourceInterceptor.java` | 请求侧唯一入口 |
| `starter-mysql/.../TenantTaskExecutor.java` | 后台任务唯一入口 |
| `starter-mysql/.../DynamicContextHolder.java` | ThreadLocal LIFO 栈 |
| `starter-mysql/.../SwitchableDataSource.java` | 动态路由数据源代理 |
| `starter-mysql/.../DataSourceContextPropagator.java` | @Async 线程传递 |
| `framework-spi/.../TenantDataSourceResolver.java` | SPI 接口 + NOOP |
| `framework-spi/.../TenantRoutingDecision.java` | record（authorized + DataSource） |
| `system-starter/.../TenantDataSourceFeignResolver.java` | Feign 远程适配器（唯一 SPI 实现） |
| `system-core/.../TenantAuthServiceImpl.java` | 用户-租户授权校验 |

---

### Env Tag 环境染色路由（灰度发布）

> ⚠️ 此 tag 指 **Spring Cloud 流量染色 / 灰度标签**，**不是** Sa-Token 的 tag！核心组件在 `starter-tag` + `starter-nacos`。

| 属性 | 说明 |
|------|------|
| 入口请求头 | `X-Env-Tag`（header）/ `env-tag`（Nacos metadata） |
| 默认值 | `default`（公共基准服务，metadata 空的实例） |
| 核心组件 | OncePerRequestFilter（Servlet）/ WebFilter（WebFlux 网关）/ EnvTagContextHolder（TransmittableThreadLocal）/ TagLoadBalancer（ReactorServiceInstanceLoadBalancer）/ Feign RequestInterceptor（自动透传） |
| 网关安全 | `clean-header=true` 时生产环境清洗外部 X-Env-Tag，只信任内部设置的 |

#### 三层路由策略（TagLoadBalancer）

| 优先级 | 策略 | 行为 |
|--------|------|------|
| ① 精准匹配 | `metadata.env-tag == X-Env-Tag` | 随机挑匹配实例；`strict=true` 匹配不到直接阻断（不兜底） |
| ② 默认兜底 | `metadata.env-tag` 为空 | 路由到公共基准服务实例 |
| ③ 紧急容灾 | 全部实例 | 兜底的兜底 |

**保留字**：`X-Env-Tag=default` 强制走第 ② 步，跳过精准匹配。

#### 自动透传机制

- **Feign 自动续传**：Feign RequestInterceptor 自动把 `EnvTagContextHolder.getTag()` 写入下游请求头
- **@Async 自动继承**：`EnvTagContextPropagator`（AsyncContextPropagator SPI）被 starter-web 收集，子线程 TTL 自动继承
- **网关生产环境清洗**：WebFlux WebFilter 清洗外部 X-Env-Tag 防伪造

#### 实用场景速查

| 场景 | 配置 | 说明 |
|------|------|------|
| 灰度发布 | Nacos 实例 metadata 设 env-tag=gray/prod/v2 | 前端按用户类型加不同 X-Env-Tag 路由到指定实例组 |
| 多套 DB 并行开发 | env-tag=dev/test | 调用方 X-Env-Tag 控制路由到不同环境服务 |
| strict 严格模式 | `mcdull.tag.strict=true` | 精准匹配不到 → EmptyResponse，不悄悄兜底 default |
| FeatureFlag 分支 | `ctx.getTag()` 判断 | 代码里读 tag 做功能开关，`v2/gray` 启用新流程 |
| 网关防伪造 | `mcdull.tag.clean-header=true` | 生产环境清洗外部 X-Env-Tag，只信任内部设置的标签 |

#### 使用方式（极简）

```java
// 依赖 framework-api-tag（不需要 starter-tag）
EnvTagContext ctx = applicationContext.getBean(EnvTagContext.class);
String tag = ctx.getTag();

// 或者直接 ThreadLocal（需要 starter-tag）
String tag = EnvTagContextHolder.getTag();
```

#### yml 核心项

```yaml
mcdull:
  tag:
    enabled: true          # 总开关
    strict: false          # true=精准匹配不到直接阻断不兜底
    clean-header: true     # 网关生产环境清洗外部 X-Env-Tag
```

#### 关键文件

| 文件 | 职责 |
|------|------|
| `framework-api-tag/.../EnvTagContext.java` | 被动契约（HEADER_ENV_TAG / META_ENV_TAG / DEFAULT_TAG + getTag()） |
| `starter-tag/.../config/TagAutoConfiguration.java` | 自动装配：Servlet Filter / WebFlux Filter / Feign Interceptor |
| `starter-tag/.../context/EnvTagContextHolder.java` | TransmittableThreadLocal 持有者 |
| `starter-tag/.../core/TagLoadBalancer.java` | 三层路由策略 |
| `starter-tag/.../context/EnvTagContextPropagator.java` | AsyncContextPropagator SPI 实现 |

---

### 国际化（i18n）

> 入口在 `starter-web`，Locale 由 `CustomizeLocaleResolver` 从请求头/会话解析。**禁止硬编码多语言字符串**。

| 降级优先级 | 来源 | 说明 |
|-----------|------|------|
| ① | DB backend 表 | 业务自定义消息（system 管理，可动态刷新） |
| ② | DB framework 表 | 框架内置消息 |
| ③ | classpath properties | `classpath*:i18n/message_{locale}.properties` 兜底 |
| ④ | 直接返回 key | 找不到不抛异常，直接把 key 当结果返回 |

| 规则 | 说明 |
|------|------|
| 使用方式 | Controller/Service 里用 `getMessage('key')`（通过 `DynamicLocaleMessageSourceImpl` 统一入口） |
| SPI 扩展 | 自定义数据源实现 `framework-spi/.../I18nMessageProvider.java` |
| system 侧 DB 实现 | `system-core/.../I18nMessageProviderImpl.java`（查 backend + framework 两张 i18n 表） |
| 新增 key | **先加 DB 记录**，再在 properties 加兜底，避免找不到直接返回 key 字符串 |

**关键文件**：`DynamicLocaleMessageSourceImpl` / `CustomizeLocaleResolver` / `I18nMessageProvider SPI`

---

### 🔐 Sa-Token 安全认证架构（三层防御）

> ⚠️ 项目用 **Sa-Token 1.42.0**，**不用 Spring Security**。Gateway 用 `sa-token-reactor-spring-boot3-starter`（WebFlux），业务服务用 `sa-token-spring-boot3-starter`（Servlet）。

```mermaid
graph TB
    subgraph "🔵 外部请求"
        client[HTTP Request<br>Authorization: Bearer xxx<br>Same-Token: gateway-iss-123]
    end

    subgraph "🟤 Gateway（WebFlux Reactor）— 第一道闸"
        gw_forward["ForwardAuthFilter（GlobalFilter）<br>⚠️ 用 SaSameUtil.getToken()<br>覆盖客户端 Same-Token<br>防止伪造"]
        gw_sa_reactor["SaReactorFilter<br>→ /api/platform/**<br>用 ADMIN_STP_LOGIC.checkLogin()<br>→ 其他路由<br>用 StpUtil.checkLogin()<br>→ 异常码 11016=过期 / 其他=未登录"]
    end

    subgraph "🟠 业务微服务（Servlet）— 第二道闸"
        cors[CorsFilter]
        trace[HttpTraceLogFilter<br>starter-web]
        auth_filter["AuthSessionFilter<br>starter-security, order=3<br>① OPTIONS → 直接放行<br>② SaSameUtil.checkToken()<br>③ 跳过 permit-paths<br>④ validateAndGetUser(url)"]
        ex_advice["SaTokenExceptionAdvice<br>catch SaTokenException<br>→ Result<?>"]
        sa_check["@SaCheckEL / @SaCheckPermission<br>sa-token-spring-el AOP"]
        audit["AuditAspect<br>@Before Controller 包<br>从 @SaCheckEL 提取权限码<br>写入 UserSession.permissionCode"]
    end

    subgraph "🟡 framework-starter-security — 自动装配"
        auto["AuthAutoConfiguration<br>注册全部鉴权 Bean"]
        spi_perm["RemoteUserDetailsService<br>StpInterface 通用实现<br>@ConditionalOnMissingBean 让位"]
        spi_cred["SaTokenInternalCredentialProvider<br>封装 SaSameUtil.getToken()<br>60s 本地缓存"]
        annot_cfg["AnnotationAuthConfig<br>@SaCheckEL 表达式根注入<br>stpAdmin = StpKit.ADMIN"]
        permit_guard["PermitPathsGuard<br>生产环境禁止 permit-paths<br>fail-fast"]
    end

    subgraph "🔵 framework-api-security — 被动契约"
        stp_kit["StpKit<br>DEFAULT / ADMIN / APP_USER<br>多账号体系门面"]
        user_details["AbstractUserDetailsService<br>StpInterface 抽象基类"]
        password_util["PasswordUtil<br>BCrypt(12轮)"]
    end

    subgraph "🟢 framework-spi — 扩展点"
        spi_perm_resolver["UserPermissionResolver<br>权限数据源 SPI"]
        spi_perm_info["UserPermissionInfo<br>getPermissionList() + getRoleList()"]
        spi_cred_provider["InternalCredentialProvider<br>内部调用凭证 SPI"]
    end

    subgraph "🟣 system 模块 — 权限数据源 Provider"
        stp_impl["StpInterfaceImpl<br>system-core @Component<br>Admin 直接返回 ALL_CODE<br>普通用户查 DB → Redis 缓存 60s"]
        authority["Authority.login()<br>StpUtil.login(userId, device)<br>→ Session.set(CACHE_USER)"]
        admin_login["AdminUserServiceImpl.login()<br>StpKit.ADMIN.login(adminId)"]
    end

    subgraph "🟤 Redis — Token/Session 持久化"
        redis[(Redis<br>sa-token-redis-jackson<br>自动装配)]
    end

    %% ===== 鉴权链路 =====
    client -- "Authorization + Same-Token" --> gw_forward
    gw_forward -- "覆盖 Same-Token" --> gw_sa_reactor
    gw_sa_reactor -- "ADMIN 路由 ADMIN_STP_LOGIC.checkLogin 其他 StpUtil.checkLogin" --> redis
    gw_sa_reactor -- "已鉴权 + 合法 Same-Token" --> cors

    cors --> trace
    trace --> auth_filter
    auth_filter -- "SaSameUtil.checkToken + validateAndGetUser" --> redis
    auth_filter -- "未鉴权/非法 Same-Token" --> ex_advice
    auth_filter -- "通过" --> sa_check
    sa_check --> audit
    audit -- "放行" --> controller[Controller 方法]

    %% ===== SPI 扩展 =====
    auto --> spi_perm
    auto --> spi_cred
    spi_perm -- "adapt" --> spi_perm_resolver
    spi_perm_resolver -- "system-starter Feign" --> stp_impl
    stp_impl -- "有 Bean 时让位" --> spi_perm
    spi_cred_provider -- "Feign 自动注入" --> feign_interceptor[starter-feign<br>InternalCredentialInterceptor]

    %% ===== 样式 =====
    classDef entry fill:#f96,stroke:#333,stroke-width:3px,color:#fff
    classDef core fill:#ff9,stroke:#333,stroke-width:2px
    classDef spi fill:#9cf,stroke:#333,stroke-width:2px,stroke-dasharray:5 5
    classDef sys fill:#9f9,stroke:#333,stroke-width:2px
    classDef redis fill:#fc6,stroke:#333,stroke-width:2px,shape:ellipse

    class auth_filter,gw_forward,gw_sa_reactor entry
    class auto,spi_perm,spi_cred,annot_cfg,permit_guard,audit,sa_check,ex_advice core
    class spi_perm_resolver,spi_perm_info,spi_cred_provider spi
    class stp_impl,authority,admin_login sys
    class redis redis
```

---

#### 三层防御模型

| 层 | 位置 | 作用 | 组件 |
|---|---|---|---|
| ① Gateway Same-Token + 登录态 | WebFlux | 第一道闸，直接查 Redis 判断 Token | `ForwardAuthFilter`（签发覆盖）+ `SaReactorFilter`（WebFlux 场景） |
| ② 业务服务 Same-Token + 登录态 | Servlet | 第二道闸，同时解析用户会话（按 URL 选 StpLogic） | `AuthSessionFilter` |
| ③ 注解式权限校验 | 方法级 | 细粒度权限/角色控制 | `@SaCheckEL` / `@SaCheckPermission` + `AuditAspect`（写权限码入 UserSession） |

> **返回码约定**：`401` = 登录态失效（未登录 / 认证过期 / 凭证非法），前端清理登录态并跳转登录页；`403` = 权限不足（菜单/按钮权限、角色、租户越权），前端仅提示"权限不足"，**不清理登录态、不跳转登录页**。`SaTokenExceptionAdvice` 按异常类型区分：`NotPermissionException` / `NotRoleException` → 403，其余 Sa-Token 异常 → 401（`TIMEOUT_LOGIN` 亦为 401）。

#### 多账号体系（StpKit 三账号）

| StpLogic | loginType | URL 匹配模式 | Session Key | 说明 |
|----------|-----------|-------------|-------------|------|
| `StpUtil` / **DEFAULT** | default | `/platform/**`、`/app/**` 之外的其余路由 | `CACHE_CURRENT_USER` | 业务端普通用户 |
| `StpKit.ADMIN` | admin | `/platform/**`（网关前缀 `/api/platform/**`） | `CACHE_CURRENT_ADMINISTRATOR_USER` | 管理端管理员 |
| `StpKit.APP_USER` | app_user | `/app/**` | `CACHE_CURRENT_APP_USER` | 移动端用户 |

#### 权限校验注解（主导方式，170+ 处）

```java
// 单权限（最常用）
@SaCheckEL("stp.checkPermission('system:user:write')")
public Result<?> update(@RequestBody UserDTO dto) { ... }

// 多权限 OR
@SaCheckPermission(value = {"system:blaze:order_detail_talent:export", 
                            "system:blaze:order_detail_customer:export"}, 
                   mode = SaMode.OR)

// Admin 权限（stpAdmin 是 AnnotationAuthConfig 注入的根对象）
@SaCheckEL("stpAdmin.checkPermission('platform:tenant:query')")

// 放行（登录验证码等公开接口）
@SaIgnore
public Result<?> getCaptcha() { ... }
```

#### 登录流程（两种）

```java
// DEFAULT 账号（Authority.java）
StpUtil.login(userEntity.getId(), device);                    // 生成 Token，写 Redis
StpUtil.getSessionByLoginId(userId, true)
    .set(GlobalConstant.CACHE_CURRENT_USER, buildCacheUser(user));

// ADMIN 账号（AdminUserServiceImpl.java）
StpKit.ADMIN.login(adminUser.getId());
StpKit.ADMIN.getSessionByLoginId(adminUser.getId(), true)
    .set(GlobalConstant.CACHE_CURRENT_ADMINISTRATOR_USER, buildCacheUser(adminUser));
```

#### yml 配置项

```yaml
sa-token:                                    # Sa-Token 原生
  token-name: Authorization                  # Token 请求头
  timeout: 86400                              # 24h（业务服务）/ -1 永不过期（C端）
  active-timeout: 1800                        # 30min（业务）/ 10d（C端）
  is-concurrent: false                        # 禁止并发登录
  is-share: false                             # 多设备不共享 Token
  token-style: tik
  auto-renew: true

mcdull:
  gateway:
    same-token-enabled: true                 # 是否校验 Same-Token（默认 true）
    no-auth:                                  # Gateway 免鉴权路径（与 mcdull-gateway/application.yml 保持一致）
      - /favicon.ico
      - /actuator/**
      - /api/system/login/getCaptcha
      - /api/system/login/enabled-captcha
      - /api/system/login
      - /api/platform/auth/login
      - /api/platform/captcha/image
      - /api/platform/i18n/bundle
      - /api/platform/i18n/public/language/options
      - /api/system/file/preview/inline
      - /api/system/file/unzip/entry/content
      - /api/system/file/unzip/export
  security:
    permit-paths:                             # 额外放行（跳过 Same-Token + 登录态）
      # ⚠️ 生产环境禁止配置，PermitPathsGuard fail-fast
      # 仅本地调试 Druid 面板使用
```

#### SPI 扩展矩阵

| SPI | Provider | Consumer | 说明 |
|---|---|---|---|
| `UserPermissionResolver` | system-starter（Feign） | starter-security RemoteUserDetailsService | 权限数据源：一次性返回权限码+角色码 |
| `InternalCredentialProvider` | starter-security（SaSameUtil 默认） | starter-feign InternalCredentialInterceptor | 内部调用凭证（Feign 自动注入 Same-Token） |

**占位符机制**：`@ConditionalOnMissingBean(StpInterface.class)` — system 服务提供本地 `StpInterfaceImpl` 时，starter-security 的通用 `RemoteUserDetailsService` 自动让位。

#### 关键文件

| 文件 | 职责 |
|------|------|
| `starter-security/.../AuthAutoConfiguration.java` | 主自动装配入口 |
| `starter-security/.../filter/AuthSessionFilter.java` | Servlet 鉴权核心闸门 |
| `starter-security/.../RemoteUserDetailsService.java` | StpInterface 通用实现 |
| `starter-security/.../SaTokenInternalCredentialProvider.java` | 内部凭证默认实现 |
| `starter-security/.../aspect/AuditAspect.java` | 提取权限码写入 UserSession |
| `starter-security/.../advice/SaTokenExceptionAdvice.java` | SaTokenException → Result |
| `api-security/.../StpKit.java` | 三账号体系门面 |
| `spi/.../UserPermissionResolver.java` | 权限数据源 SPI |
| `system-core/.../StpInterfaceImpl.java` | system 本地权限数据源 |
| `gateway/.../ForwardAuthFilter.java` | WebFlux Same-Token 覆盖 |
| `gateway/.../SaTokenConfigure.java` | WebFlux 鉴权过滤器 |

---

### ⏰ Scheduler 调度器（db-scheduler）

> 底层 **db-scheduler**（DB 行锁做分布式调度，**不用 Redisson**）。Cron 支持 5 段（自动补秒位归一化为 Quartz 6 段）和 6/7 段原样透传。

| 属性 | 说明 |
|------|------|
| 注册方式 | BeanPostProcessor 自动扫描两类任务：`McdullScheduledTask` 接口 Bean + `@McdullScheduled` 注解方法。**禁止手动注册** |
| 启动时机 | SmartLifecycle phase=Integer.MAX_VALUE（容器 ready 后最晚启动） |
| 分布式锁 | db-scheduler `SELECT FOR UPDATE` 行锁，多实例只有一个抢到锁 |
| 调度线程 | 默认 10 线程，10 秒轮询一次 `scheduled_tasks` 表 |
| 拦截器链 | `McdullExecutionInterceptor`：beforeExecution（写 RUNNING 历史 + 注入 TraceId）→ 业务执行 → afterExecution（写 SUCCESS/FAILED + 告警 + 清 TraceId） |

| 唯一表 | 来源 | 说明 |
|--------|------|------|
| `scheduled_tasks` | db-scheduler 原生 | `task_name + task_instance` PK |
| `scheduler_task_execution` | Mcdull 自定义 | `status(RUNNING/SUCCESS/FAILED/LOST)` + `trace_id` + `failure_message` |

| 数据源约束 | 说明 |
|-----------|------|
| system 单体 | `LocalSchedulerDataSourceResolver` 读本地 `spring.datasource.url` |
| 业务服务 | `SchedulerDataSourceFeignResolver`（system-starter 提供）Feign 调用 system |
| ❌ 禁止 | 不暴露 DataSource 类型 Bean、不扫描容器 DataSource Bean、不支持 master 兜底、**必须自建独立连接池**（db-scheduler 线程无 ThreadLocal，GlobalDataRoutingDataSource 用不了） |

**Cron 归一化**：5 段（Linux crontab）→ 自动补秒位 `"0 " + cron`；6/7 段（Quartz）→ 原样透传。

**两种写法（自动扫描，禁止手动注册）：**
```java
// 简单任务 → 注解
@McdullScheduled(name = "cache-warmup", cron = "${mcdull.scheduler.cache.warmup:0 0 3 * * ?}")
public void execute() { cacheService.warmup(); }

// 复杂任务 → 接口
public class DbBackupTask implements McdullScheduledTask<Void> {
    @Override
    public McdullScheduleDefinition definition() {
        return McdullScheduleDefinition.builder().name("db-backup").cron("0 0 2 * * ?").build();
    }
    @Override
    public void execute(TaskContext<Void> ctx) { backupService.fullBackup(); }
}
```

**yml 核心项**：`mcdull.scheduler.enabled` / `datasource-code` / `thread-count` / `polling-interval-ms` / `history.enabled` / `history.retention-days`

**关键文件**：`SchedulerAutoConfiguration` / `TaskRegistrarPostProcessor` / `TaskConverter` / `SchedulerDataSourceProvider` / `McdullExecutionInterceptor` / `SchedulerManager` / `TaskHistoryRepository` / `McdullScheduledTask` / `@McdullScheduled` / `SchedulerDataSourceResolver SPI`

---

### 📝 starter-flow 工作流引擎（自研轻量级）

> 不是 Camunda / Flowable / Activiti。是 mcdull 自研的轻量级流程引擎，面向简单审批流 / 状态流转场景。

| 属性 | 说明 |
|------|------|
| 类型 | 自研轻量级，**不依赖外部 BPMN 引擎** |
| 核心组件 | `ProcessFlow`（流程定义+执行）/ `ProcessDefinitionRegistry` / `NodeRegistry` + `NodeBeanPostProcessor`（扫描 `@Node` 节点 Bean）/ `JsonFileProcessDefinitionReader`（JSON 文件加载流程定义） |
| 数据持久化 | workflow 业务模块的 TENANT_TABLES：`flow_definition / flow_node / flow_task / flow_his_task / flow_instance / flow_skip / flow_user / flow_event_outbox` |
| 多租户 | TenantLineInnerInterceptor 自动追加 `WHERE tenant_id = ?` |
| 使用场景 | workflow 业务模块核心依赖；适合简单审批流、状态机、串行/并行节点编排 |
| 复杂场景 | **不适用**。需要 BPMN 2.0 图形化建模、子流程、事件网关等复杂能力时，考虑引入 Camunda |
| 关键文件 | `starter-flow/.../ProcessFlow.java` / `ProcessFlowAutoConfiguration.java` / `workflow-core/.../OutboxRelayTask.java`（与调度器联动） |

---

### Nacos 定位（重要！）

**Nacos 仅作为注册中心（Service Discovery），不做配置中心。**

| Nacos 能力 | 在 mcdull 中的使用 | 代码证据 |
|-----------|-------------------|---------|
| ✅ 服务发现 | ✅ 唯一的实例注册与发现方式 | `starter-nacos` 自动配置 |
| ❌ 配置中心 | ❌ **不加载** | `NacosAutoConfiguration` 只有 `PrometheusConfiguration` + `ShutdownDiscovery`，**没有 `LogLevelListener`** |

**配置来源优先级（应用启动时）：**
```
环境变量 → application.yml → application-{profile}.yml
```
- `SPRING_PROFILES_ACTIVE` 必须显式注入，缺失即启动失败
- 无 Apollo / Nacos Config / Spring Cloud Config 等远程配置中心
- 任务 cron 表达式支持 SpEL（`${mcdull.scheduler.xxx.cron:默认值}`），但 `${}` 解析的是本地配置，不是远程

---

## 四、🚫 绝对禁止（红线）

### 进 framework 前三问（任何类/字段/枚举放 mcdull-framework* 之前必须逐条回答）

1. **改不改？** 是否真的必须改 framework？能否放在业务模块内解决？
2. **为什么？** 它是否是被所有模块共用的技术契约，而非某个业务的细节？
3. **是否会随业务改动？** 新增成员时，是改一行业务配置，还是改框架源码让所有人重编译？

**判定规则：**
- **稳定结构**（形状不变：接口、Result、异常基类）→ 可进 framework
- **易变值集合**（枚举、字典、业务字段）→ 留业务侧，framework 只定义轻量接口
- **零引用代码** → 先删除，不沉淀
- **只有单个业务用** → 放该业务模块，不进公共层

口诀：**框架可以有形状，不能有取值表**。

### 代码归属三维判定（语义归属 → 变更频率 → 依赖范围）

"进 framework 前三问"只区分技术/业务。代码最终放哪，按顺序回答三个问题，**第一问是否决性的**：

**第一问：这是谁的概念？（语义归属）**

| 语义归属 | 放哪 | 例子 |
|---|---|---|
| **技术机制**（所有服务都得有，与业务无关） | `framework` | `Result`、异常基类、`@DynamicDateFormat`、`TenantDataSourceResolver` |
| **平台服务契约**（平台底座对外提供的能力） | 对应 `*-api`（如 `system-api`） | 审计上报 API、数据源描述符下发、任务调度契约 |
| **业务概念**（某个业务域的理解） | 业务侧公共区或各 `core` | `@AuditDescription`、业务枚举、area/user 语义 |

口诀：**framework 不认识业务；平台能力走 api 契约；业务语义留业务侧**。

**第二问：改动频率如何？**（在所属层内部决定怎么组织）

稳定与易变决定层内分区，例如 `business-common` 内分 `infra` / `domain` 两区。频率只影响同一层内的摆放，**不能因为"稳定"就把业务概念塞进 framework**——稳定性不是越层的理由。

**第三问：几个模块用？**（决定代码共享还是契约服务化）

1 个模块 → 放该业务 `core`；2+ 且稳定 → 公共层共享代码；高频且 2+ 模块 → 禁止 compile 代码共享，改契约 + 服务化（Feign / 领域事件）。

**案例：audit 的完整归属**（framework 整条链路都不参与）
- **共享三件套**（`common.domain`）：`Audit` 接口 + `@AuditDescription` 注解**定义** + `AuditUtil` 转换算法。三者内聚、可被多业务复用，是一组稳定形状——不因某业务新增 label 而改动。
- **业务私有**：各业务的 `*Audit` 快照类 + 字段上的 `label` / `tagCharacter` 取值——每个域定义自己的字段与中文名，不共享。
- **展示形态**：`AuditValueKind`（`SCALAR` / `MULTI_SELECT` / `TABLE` / `TREE`）描述值以什么形状呈现，属稳定形状放 `common.domain`；**不得镜像 `FormItemControlTypeEnum` 等前端控件枚举**，否则 common 会反向依赖业务 api。
- 传输端（`system-api`）：`AuditReportApi` / `AuditRecordEvent`，业务用 `AuditUtil` **转换后**再上报，契约只传结果字符串/JSON，不传描述规则——这是平台服务契约，不是 framework 契约
- 归集端（`system-core`）：唯一持有审计表与查询界面
- 反例：一旦 framework 出现 `AuditRecord {operator, bizType, before, after}`，就开始认识"业务操作"，违反"framework 不认识业务"铁律；哪怕它只是个 record

口诀：**框架可以有形状，不能有取值表；公共层可以有稳定工具，不能有高频业务规则；平台服务走 api，不进 framework**。

### business-common 内部双区

`business-common` 不是同质的公共池，内部按变更频率分两区，准入标准不同：

| 子区 | 放什么 | 准入标准 |
|---|---|---|
| `common.infra`（稳定工具） | excel / pdf / dump / mysql | 不认识业务概念；改动不需要业务方评审 |
| `common.domain`（业务公共） | audit 三件套（`Audit`/`@AuditDescription`/`AuditUtil`）/ `AuditValueKind` / enums / area / user | 稳定形状可共享；易变的 label 取值留在各业务快照类 |

- **稳定形状 + 易变取值分离**是推荐模式：`Audit` 接口、`@AuditDescription` **注解定义**、`AuditUtil`、`AuditValueKind` 是稳定形状，留在 `common.domain` 供多业务复用；`label` / `tagCharacter` / 排序等取值写在各业务自己的 `*Audit` 快照类上，是业务私有。
- 注意区分：注解**定义**共享、注解**取值**私有。`@AuditDescription` 是共享词汇表，各业务填的中文名互不相同。
- `common.domain` 只放"业务概念的产生端工具"。审计上报契约属于平台服务，放 `system-api`（见上一节三维判定案例），不放 framework，也不放 common。
- `common.domain` 中任一能力同时满足"高频改动 + 3+ 模块依赖"→ 退出公共层，改契约 + 服务化，不靠 compile 依赖传播变更。
- 两区边界应由 ArchUnit 守护（`common.infra` 不得依赖 `common.domain`；common 不得依赖业务 `api` / `core` / `starter`），当前规则库尚未覆盖，待补。

### 公共层解耦模式（AGENTS.md 独有的实战规则）

当 `business-common` 的工具类需要业务模型（如 system-api 的 BO）时，**禁止让 common 依赖业务 api**。按模型稳定性选择解耦方式：

| 模型性质 | 例子 | 解耦方式 |
|---------|------|---------|
| **稳定结构契约**（形状固定、出现在 api 契约签名里） | `IAreaVO`（4 个固定方法） | **上移**到 framework-base，api 原接口保留为兼容壳 `extends` 它 |
| **易变业务模型**（字段会增减、只在工具内部用） | `DynamicFieldBO` | **轻量接口解耦**：base 定义最小接口（`getName`/`getDropdownList`/`isSelectable`），业务模型 implements 它；工具只认接口 |

**要点：**
- 枚举判断（`isSelectable`）留在业务模型内部，保住类型安全
- 工具类参数用 `? extends` 协变：`Map<String, ? extends List<? extends ExcelField>>`，调用方无需改代码

### 架构 / 依赖方向
- **禁止反向依赖**。方向是 `framework ← business-common ← business-{module}`，反过来就是红线。
- **禁止在 xxx-api 模块放 Spring Bean**。api 必须完全被动（只能放类型、DTO、VO、枚举、常量、fallback 类型、双方共享的编解码如 `DataSourceCipher`）。禁止 `@Component` / `@Service` / `@Configuration` 等注解。
- **禁止让 api 依赖 core 或 starter**。Starter 只由 bootstrap 引用。

### 模型边界（完整约定，含已知例外）

| 表示 | 命名 | 归属包 | 允许出现的位置 | 职责 |
|------|------|--------|---------------|------|
| 持久化实体 | `*Entity` | `..model.entity..` | 仅 Mapper ↔ Service | 与表结构一一对应 |
| 契约 DTO | `*DTO` | `..api.model.dto..` / `..model.dto..` | 跨服务 RPC 入/出参 | 服务间传输，**不绑定展示格式注解** |
| 视图 VO | `*VO` | `..model.vo..` | 仅 Controller 出参 | 携带展示关注点（时区、日期格式、菜单树结构） |
| 命令 DTO | `*AddDTO` / `*UpdateDTO` / `*QueryDTO` | `..model.dto..` | 仅 Controller 入参 | 按操作分化校验规则，是合法多态而非冗余 |
| 业务/会话 BO | `*BO` / `*SessionBO` | `..model.bo..` | Service / Manager 内部 | 承载不属于实体的视角字段（ip、userAgent、userType） |

**绝对禁止：**
- ❌ `*Entity` 出现在 Controller 签名或 api 契约中（表结构泄漏、敏感字段外传）
- ❌ `*VO extends *Entity`（视图层必须组合，ArchUnit 角色规则守护）
- ❌ api 契约包引用 core / starter 包中的任何类

**已知例外（有意识，不必急着消除）：**
- `UserVO extends UserDTO`：契约 DTO 字段被视图层复用，仅追加两个带 `@DynamicDateFormat` 的日期字段。同名字段有遮蔽隐患，新增同类视图对象时优先显式组合。

### 数据源归属（8 条硬性约束）

| # | 约束 | 说明 |
|---|------|------|
| 1 | system 是所有数据源连接信息的**唯一权威来源** | 租户库、统一调度库、平台级库的连接描述符、密钥、驱动、schema 版本均由 system 通过 system-api 提供 |
| 2 | **业务服务禁止本地持有任何数据源连接信息** | 不得在 bootstrap yml / Nacos 配置 / 环境变量中写 JDBC URL / 用户名 / 密码；禁止 `spring.datasource.url`、`mcdull.scheduler.data-source-url` 等任何本地连接串 |
| 3 | system 管理库是唯一本地例外 | 仅 `system-bootstrap` 通过 `SYSTEM_DB_*` 环境变量注入 |
| 4 | system 对外下发连接描述符 + 密钥 | 业务服务在内存中持有明文，不打印日志、不落 Redis、不落盘、不进入异常栈 |
| 5 | framework starter **不得直接依赖 system-api** | framework 定义窄 SPI（如数据源解析器），system-starter 提供适配器并在 bootstrap 装配；默认实现由 `@ConditionalOnMissingBean` 保留，保证单体/微服务两种形态 |
| 6 | "由 system 提供数据源"指连接信息来源 | db-scheduler 等依赖行锁/事务的组件仍**必须直连 JDBC**，只是连接参数来自 system |
| 7 | 无法从 system 获取数据源时一律 **fail-fast** | 禁止 master 兜底、禁止沿用本地默认库、禁止静默降级 |
| 8 | 表结构由 `release/` 下全量/增量 SQL 发布物维护 | starter 不执行 DDL，只做表存在性校验与清晰报错 |

### Nacos / 配置
- **禁止引入 Nacos Config 或任何远程配置中心**。配置来源是 application.yml + 环境变量。
- **禁止把 cron 表达式硬编码写死**。用 SpEL + application.yml，配合 `SPRING_PROFILES_ACTIVE` 区分环境。
- **禁止在代码里 `new` Nacos ConfigService 直接读远程配置**。不支持。

### 调度器
- **禁止新建 scheduler 数据库表**。统一调度库只有 db-scheduler 的 `scheduled_tasks` + Mcdull 自定义的 `scheduler_task_execution`。
- **禁止引入 Redisson 做分布式锁**。db-scheduler 通过数据库 `SELECT FOR UPDATE` 行锁处理并发。
- **禁止手写 cron 解析器**。5 段自动补秒位归一化为 Quartz 6 段。
- **禁止在 Controller 层写调度任务**。ArchUnit 会拦截。

### 国际化
- **禁止在 Controller / Service 里硬编码多语言字符串**。用 `getMessage('key')`。
- **禁止绕过三级降级直接查 properties 或 DB**。通过 `DynamicLocaleMessageSourceImpl` 统一入口。

### 代码生成
- **禁止 `System.out.println` / `printStackTrace`**。用 `@Slf4j` + `log.info/error/warn`。
- **禁止 `catch (Exception)` 吞异常**。要么抛出，要么 `log.error` 并明确处理。
- **禁止 Mapper 包路径不在 `..web.mapper..`**。

### 反模式清单（AI 最爱犯的坑）

| 反模式 | 案例 | 正确做法 |
|--------|------|---------|
| 值集合下沉 framework | 把 `FormItemControlTypeEnum` 等枚举塞进 framework-api | 否决；稳定结构上移 base（加轻量接口），易变模型留业务侧 |
| 公共层依赖上层 | `business-common` 依赖 `system-api` | 结构上移 base + 轻量接口解耦（不是删类） |
| 工具认识业务枚举 | `ExcelTemplateUtil` 判断 `== SELECT` | 判断收进业务模型的 `isSelectable()` 方法，工具只调布尔方法 |
| 凭不可靠统计删代码 | 误判类为 0 引用 | 证据反直觉必交叉验证；AI 删代码前一定要用 Grep 全文搜一遍 |
| 死代码沉淀 | 空模块、无引用类 | 可靠统计确认 0 引用后再删；没有消费方就不建 starter，没有对外契约就不建 api |

铁律：**诊断未闭环，不动手术；证据反直觉，必先复核。**

---

## 五、✅ 必须遵守

### 新建业务模块（判定规则）

必须遵循四段式结构，**复制 ArchitectureTest**，参考 `mcdull-business-system/system-core/src/test/.../SystemArchitectureTest.java`。

**模块职责判定规则：**

| 模块 | 包根 | 放什么 | 谁可以依赖 |
|------|------|--------|-----------|
| `xxx-api` | `io.gitee.dqcer.mcdull.xxx.api` | `*Api` / `*ApiDef` 契约、DTO、VO、枚举、常量、fallback 类型、双方共享编解码 | 本业务 core/starter、其他业务 core |
| `xxx-starter` | `io.gitee.dqcer.mcdull.xxx.starter` | 远程接入：`Enable*FeignClients`、fallback 实例注册、framework SPI 的 Feign 适配器、`AutoConfiguration.imports` | **只有**其他服务的 bootstrap |
| `xxx-core` | `io.gitee.dqcer.mcdull.xxx.core` | 业务实现、带 `@Primary` 的本地契约实现、本地 SPI 实现 | 只有本业务 bootstrap |
| `xxx-bootstrap` | `io.gitee.dqcer.mcdull.xxx` | 启动类与环境配置 | 无 |

**三问（AI 建模块前必须回答）：**
- **会注册 Bean 的代码不进 api**。fallback 的*类型*留 api（`@RpcClient(fallback=...)` 要引用它），*实例*由 starter 注册。
- **starter 归属被调用方**。例如 `system-starter` 被所有业务 bootstrap 依赖，但它放在 `mcdull-business-system` 内，随 system 接口一起改，不下沉 common。
- **角色由引入的模块决定，不由配置开关决定**。单体合并部署时 starter 的 `@ConditionalOnMissingBean` 让位给本地 core 实现。
- **没有消费方就不建**。无远程消费方不建 starter，无对外契约不建 api。

### 写调度任务（两种方式，按需选择）

**简单任务 → 注解方式：**
```java
@Component
public class MyJob {

    @McdullScheduled(name = "my-daily-task", cron = "${mcdull.scheduler.my.cron:0 0 2 * * ?}")
    public void execute() {
        // 无参数、返回 void
    }
}
```
注解来自 `io.gitee.dqcer.mcdull.framework.scheduler.annotation.McdullScheduled`。

**复杂任务 → 接口方式：**
```java
@Component
public class MyJob implements McdullScheduledTask<Void> {
    @Override
    public McdullScheduleDefinition definition() {
        return McdullScheduleDefinition.builder().name("my-daily-task").cron("0 0 2 * * ?").build();
    }

    @Override
    public void execute(TaskContext<Void> context) { ... }
}
```

任务注册由 `TaskRegistrarPostProcessor` 在 Bean 创建阶段自动扫描收集，**禁止手动注册**。

### Controller 约定
- 返回 `Result<T>` 包装
- 用 `@Tag` 注解 OpenAPI 分组
- 入参用 `*AddDTO` / `*UpdateDTO` / `*QueryDTO`，出参用 `*VO`
- **禁止直接接收 / 返回 *Entity**

### 多租户开发
- 业务服务**禁止**本地持有数据源配置，所有数据库连接由 system 的 `TenantDataSourceResolver` SPI 下发
- 请求侧：拦截器自动切库，Controller/Service 无需关心租户逻辑
- 任务侧：用 `TenantTaskExecutor` 遍历所有租户执行，`resolveForTasks()` 批量解析连接

### 国际化开发
- 消息 key 同时维护在 DB（system 服务管理）和 classpath properties（框架内置兜底）
- 新增 i18n key 时，先加 DB 记录，再在 properties 加兜底，避免找不到直接返回 key 字符串
- Locale 从请求头（`CustomizeLocaleResolver`）或用户会话获取

### ArchUnit 守护
所有架构规则在 `mcdull-framework-enforcer` 的 `ArchitectureEnforcer` 里统一定义，包括：
- 分层调用规则
- Entity 不得泄漏到 Controller
- DTO / VO / Entity / BO / Enum 命名与放置规则
- api 被动性规则
- starter 引用方向
- 禁止标准输出、禁止泛型异常

**如果构建因为 ArchUnit 失败，先读规则定义再改代码，不要去"绕过"。**

---

## 六、📚 参考实现索引

**新建代码前，先读这些文件并照着抄：**

| 场景 | 参考路径 |
|------|---------|
| Starter 自动装配模式 | `mcdull-framework-starters/mcdull-framework-starter-scheduler/src/main/java/.../config/SchedulerAutoConfiguration.java` |
| Starter Properties 定义 | `mcdull-framework-starters/mcdull-framework-starter-scheduler/src/main/java/.../config/SchedulerProperties.java` |
| Nacos 仅服务发现 | `mcdull-framework-starters/mcdull-framework-starter-nacos/src/main/java/.../NacosAutoConfiguration.java` |
| 租户数据源拦截器 | `mcdull-framework-starters/mcdull-framework-starter-mysql/src/main/java/.../interceptor/DynamicDatasourceInterceptor.java` |
| 租户 SPI 接口 | `mcdull-framework-spi/src/main/java/.../datasource/TenantDataSourceResolver.java` |
| 租户 Feign 适配器 | `mcdull-business-system/system-starter/src/main/java/.../tenant/TenantDataSourceFeignResolver.java` |
| 国际化三级降级 | `mcdull-framework-starters/mcdull-framework-starter-web/src/main/java/.../component/impl/DynamicLocaleMessageSourceImpl.java` |
| i18n SPI 接口 | `mcdull-framework-spi/src/main/java/.../I18nMessageProvider.java` |
| i18n DB 实现 | `mcdull-business-system/system-core/src/main/java/.../web/service/impl/administrator/I18nMessageProviderImpl.java` |
| Api 契约接口模式 | `mcdull-business-system/system-api/src/main/java/.../*Api.java` |
| 架构测试模板 | `mcdull-business-system/system-core/src/test/java/.../SystemArchitectureTest.java` |
| 架构规则定义 | `mcdull-framework-enforcer/src/main/java/.../ArchitectureEnforcer.java` |
| DTO 命名/放置规则 | 搜索 `ArchitectureEnforcer.dtoPlacementRules()` |

---

---

## 七、工作流提醒

AI 在本项目中协作时，请按以下节奏：

1. **动手前先搜**：项目里有没有类似实现？先读再写。
2. **进 framework 前三问**（见第四节红线首条）：真的必须进吗？是所有模块共用的技术契约吗？会不会随业务改？
3. **写完跑测试**：ArchUnit 测试在 `mvn test` 阶段自动执行，违规立刻暴露。
4. **不绕过规则**：如果 ArchUnit 拦截了你，说明设计有问题——回到第 1 步，不是去改测试。

## 八、编码完成后必须同步更新相应文档