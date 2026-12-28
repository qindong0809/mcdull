# `mcdull-gateway` 快速开始说明书

`mcdull-gateway` 是基于 Spring Cloud Gateway 的统一微服务网关，默认监听 `9090` 端口。配置规范与业务服务保持一致：

- profile 统一为 `local` / `test` / `prod`
- `SPRING_PROFILES_ACTIVE` 必填，缺失时启动失败（fail-fast）
- 全环境默认接入 Nacos：仅作为服务注册中心（服务发现），不接入配置中心
- 核心路由写在本地并随 Git 版本受控管理

---

## 1. 一键复制环境变量

### 1.1 本地 local

```text
SPRING_PROFILES_ACTIVE=local;NACOS_ADDR=mcdull.io:8848;NACOS_USER=nacos;NACOS_PWD=123456;GATEWAY_SERVER_PORT=9090;GATEWAY_REDIS_HOST=mcdull.io;GATEWAY_REDIS_PORT=6379;GATEWAY_REDIS_DB=1;GATEWAY_REDIS_PASSWORD=;GATEWAY_REDIS_TIMEOUT=3s;GATEWAY_LOG_PATH=./logs;SPRING_BOOT_ADMIN_USERNAME=admin;SPRING_BOOT_ADMIN_PASSWORD=change-me-12chars-plus
```

粘贴到 IDEA 的 `Environment variables` 后，运行 `io.gitee.dqcer.mcdull.gateway.GatewayApplication` 即可。

> 若本机 Nacos 仍是默认的 `nacos/nacos`，把 `NACOS_PWD=123456` 改为 `NACOS_PWD=nacos`。
> 若 Nacos 在本地，把 `NACOS_ADDR` 改为 `localhost:8848`。

### 1.2 测试 test

```text
SPRING_PROFILES_ACTIVE=test;NACOS_ADDR=mcdull.io:8848;NACOS_USER=nacos;NACOS_PWD=123456;GATEWAY_SERVER_PORT=9090;GATEWAY_REDIS_HOST=mcdull.io;GATEWAY_REDIS_PORT=6379;GATEWAY_REDIS_DB=1;GATEWAY_REDIS_PASSWORD=;GATEWAY_REDIS_TIMEOUT=3s;GATEWAY_LOG_PATH=./logs;GATEWAY_TAG_ENABLED=true;SPRING_BOOT_ADMIN_URL=http://localhost:9000;SPRING_BOOT_ADMIN_USERNAME=admin;SPRING_BOOT_ADMIN_PASSWORD=请替换
```

### 1.3 生产 prod（示例值需替换为真实值）

```text
SPRING_PROFILES_ACTIVE=prod;NACOS_ADDR=prod.mcdull.io:8848;NACOS_USER=prod_nacos;NACOS_PWD=请替换;GATEWAY_SERVER_PORT=9090;GATEWAY_REDIS_HOST=prod.mcdull.io;GATEWAY_REDIS_PORT=6379;GATEWAY_REDIS_DB=1;GATEWAY_REDIS_PASSWORD=请替换;GATEWAY_REDIS_TIMEOUT=3s;GATEWAY_LOG_PATH=/data/logs/mcdull-gateway;GATEWAY_TAG_ENABLED=true;SPRING_BOOT_ADMIN_URL=http://admin.prod:9000;SPRING_BOOT_ADMIN_USERNAME=admin;SPRING_BOOT_ADMIN_PASSWORD=请替换
```

---

## 2. Nacos 注册中心

Nacos 仅作为服务注册中心使用，不接入配置中心，无需准备任何共享 Data ID。默认使用 `public` 命名空间；若需要独立命名空间，追加：

```text
NACOS_NAMESPACE=local
```

业务配置（数据源、Redis、Sa-Token、限流、日志级别等）全部通过环境变量或本地 `application-*.yml` 注入。

---

## 3. 环境变量速查

| 变量 | 必填 | 示例值 | 说明 |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | 是 | `local` | 可选 `local` / `test` / `prod` |
| `NACOS_ADDR` | 否 | `mcdull.io:8848` | Nacos 地址 |
| `NACOS_USER` | 否 | `nacos` | Nacos 账号 |
| `NACOS_PWD` | 否 | `123456` | Nacos 密码，按实际环境调整 |
| `NACOS_NAMESPACE` | 否 | 空 | 默认 `public` 命名空间 |
| `ENV_TAG` | 否 | 本机用户名 | `local` 下的流量染色标签 |
| `GATEWAY_SERVER_PORT` | 否 | `9090` | 网关端口 |
| `GATEWAY_REDIS_HOST` | local 否 / test、prod 是 | `localhost` | Redis 地址，全局限流与 Sa-Token 会话依赖 |
| `GATEWAY_REDIS_PORT` | 否 | `6379` | Redis 端口 |
| `GATEWAY_REDIS_DB` | 否 | `1` | Redis 库，需与 `SYSTEM_REDIS_DB` 保持一致 |
| `GATEWAY_REDIS_PASSWORD` | 否 | 空 | Redis 密码 |
| `GATEWAY_REDIS_TIMEOUT` | 否 | `3s` | Redis 连接超时 |
| `GATEWAY_LOG_PATH` | 否 | `./logs` | 日志根目录 |
| `GATEWAY_TAG_ENABLED` | 否 | `true` | 标签路由开关，`local` 固定关闭 |
| `SPRING_BOOT_ADMIN_URL` | 否 | `http://localhost:9000` | `prod` 必填 |
| `SPRING_BOOT_ADMIN_USERNAME` | 否 | `admin` | SBA Client 注册账号；未配置时回退到 `MONITOR_SECURITY_USER` |
| `SPRING_BOOT_ADMIN_PASSWORD` | 是（启用监控注册时） | 无 | SBA Client 注册密码；未配置时回退到 `MONITOR_SECURITY_PASSWORD` |

---

## 4. 路由规则

当前本地受控路由：

| 路由 ID | 路径 | 目标服务 | 说明 |
|---|---|---|---|
| `administrator-bootstrap-api` | `/api/platform/**` | `lb://system-bootstrap` | `StripPrefix=1`（后端控制器自带 `/platform` 前缀） |
| `system-bootstrap-api` | `/api/system/**` | `lb://system-bootstrap` | `StripPrefix=2` |
| `blaze-bootstrap-api` | `/api/blaze/**` | `lb://blaze-bootstrap` | `StripPrefix=2` |
| `workflow-bootstrap-api` | `/api/workflow/**` | `lb://workflow-bootstrap` | `StripPrefix=1` |
| `ticket-bootstrap-api` | `/api/ticket/**` | `lb://ticket-bootstrap` | `StripPrefix=1` |
| `assistant-bootstrap-api` | `/api/assistant/**` | `lb://assistant-bootstrap` | `StripPrefix=1` |

完整配置见 `src/main/resources/application.yml`。

`local` 开启服务发现自动路由，`test` / `prod` 一律关闭，避免内部接口绕过网关鉴权。

---

## 5. 启动与验证

```bash
mvn -pl mcdull-support/mcdull-gateway spring-boot:run
```

启动成功后验证：

- 健康检查：`http://localhost:9090/actuator/health`
- 平台管理转发：`http://localhost:9090/api/platform/xxx`
- 系统接口转发：`http://localhost:9090/api/system/xxx`
- 工作流转发：`http://localhost:9090/api/workflow/center/overview`
- 工单接口转发：`http://localhost:9090/api/ticket/xxx`
- AI 助手转发：`http://localhost:9090/api/assistant/xxx`
