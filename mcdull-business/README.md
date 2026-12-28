# mcdull Business Modules

## 概述

本模块包含mcdull框架的所有业务模块，实现具体的业务功能和应用逻辑。

## 模块分类

### Core Business Components（核心业务组件）
提供跨业务模块的共享功能和工具类。

- **mcdull-business-common**: 业务通用组件
  - 文档处理工具（PDF、Excel）
  - 审计、区域填充与用户引用解析
  - 业务工具类和通用 DTO

### Business Applications（业务应用模块）
实现具体的业务功能模块，每个模块按需采用 api / core / starter / bootstrap 四段式（见下方"模块架构"）。

- **mcdull-business-system**: 系统管理模块
  - 用户管理、角色权限
  - 系统配置、参数管理
  - 系统监控和日志管理

- **mcdull-business-blaze**: 核心业务模块
  - 具体业务逻辑实现
  - 业务流程处理
  - 数据分析和报表

- **mcdull-business-workflow**: 工作流模块
  - 基于自研starter-flow引擎的流程管理
  - 复杂业务流程定义和执行
  - 流程实例和任务管理
  - 流程监控和审计

- **mcdull-business-focus**: Focus 业务模块

- **mcdull-ticket**: 工单服务模块（api / core / bootstrap 三段式）

### Samples & Examples（示例演示模块）
提供学习和参考的示例代码。

- **mcdull-business-demo**: 可运行的演示模块
  - 演示任务 CRUD：Controller → Service → Manager → Mapper 完整链路
  - api/core 分包：契约枚举、DTO/VO、标记接口与校验注解
  - 配置与验证：本地/生产配置模板、SQL 初始化脚本、ArchUnit 架构守护测试
  - 详细接入说明见 [mcdull-business-demo/README.md](mcdull-business-demo/README.md)

## 模块架构

业务模块沿用 framework 的 api / core / starter 命名，一个仓库只有一套词：

```
business-module/
├── module-api/         # 契约：*Api / *ApiDef、DTO、VO、枚举、常量（只放类型）
├── module-starter/     # 远程接入：Feign 启用注解、fallback 注册、SPI 适配器、自动装配（按需建）
├── module-core/        # 实现：Controller、Service、Manager、Mapper、本地契约实现
└── module-bootstrap/   # 组装根：启动类与环境配置，决定引入哪些 core / starter
```

### 分层职责

| 模块 | 放什么 | 是否有副作用 | 谁依赖它 |
|---|---|---|---|
| `xxx-api` | 服务接口、DTO、VO、枚举；枚举是不实现框架 `IEnum` 的纯 POJO，因此 api 不依赖 `mcdull-framework-starter-web` | 无，禁止出现 `@Component` / `@Configuration` / `@AutoConfiguration`（ArchUnit 守护） | 本业务 core、其他业务 core、本业务 starter |
| `xxx-starter` | 远程调用本业务所需的一切：`Enable*FeignClients`、fallback 实例、framework SPI 的 Feign 适配器、`AutoConfiguration.imports` | 有，引入即生效 | 只有其他业务的 bootstrap |
| `xxx-core` | 具体业务逻辑：Controller、Service、Manager、Mapper、带 `@Primary` 的本地契约实现 | 由 bootstrap 装配 | 只有本业务 bootstrap |
| `xxx-bootstrap` | 启动类、`application*.yml`、`logback*.xml` | 组装根 | 无 |

没有远程消费方的业务不建 starter；没有对外契约的业务不建 api（当前 blaze、focus 即如此）。

## 设计原则

1. **模块解耦**: 业务模块之间通过 api 契约通信，禁止依赖其他业务的 core
2. **分层清晰**: 分层以ArchUnit规则为准：常规链路Controller → Service → Manager → Mapper；ServiceImpl<M,T>使Service可直连Mapper，禁止Controller直接访问Mapper
3. **职责单一**: 每个模块专注于特定的业务领域
4. **可独立部署**: 每个模块都可以独立打包和部署

## 依赖关系

- 业务 core 可以依赖其他业务的 api（只拿类型）
- 远程调用其他业务时，由本服务的 bootstrap 引入对方的 starter；core 不得依赖任何 starter（ArchUnit 守护）
- 禁止业务模块直接依赖其他模块的 core
- 所有业务模块都可以使用business-common中的工具类
- 通过Feign客户端实现模块间的服务调用

## 注意事项

1. **避免循环依赖**: 设计模块依赖关系时要避免循环引用
2. **接口优先**: 模块间通信优先使用 api 契约
3. **配置管理**: Nacos仅作服务注册中心，不承载业务配置；环境配置（含 `application*.yml` 与 `logback*.xml`）统一放在各 `*-bootstrap/src/main/resources`，`*-core` 只保留 mapper、i18n、模板等静态业务资源
4. **环境命名**: 全链路统一 `local` / `test` / `prod`，`SPRING_PROFILES_ACTIVE` 必填（fail-fast）
5. **事务处理**: 跨模块操作时注意分布式事务处理