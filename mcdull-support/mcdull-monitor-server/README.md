# mcdull-monitor-server

基于 Spring Boot Admin 的监控服务，默认端口 `9000`。

## 安全说明

监控平台是独立信任域，**已启用 Spring Security**：浏览器 UI 使用表单登录，SBA Client 注册使用 HTTP Basic。匿名仅可访问静态资源、错误页与 `/actuator/health`；其余端点均要求认证。

| 环境变量 | 必填 | 默认值 | 说明 |
|---|---|---|---|
| `MONITOR_SECURITY_PASSWORD` | 是 | 无 | 监控平台账号密码，至少 12 位；缺失或过短直接启动失败 |
| `MONITOR_SECURITY_USER` | 否 | `admin` | 监控平台账号用户名 |
| `MONITOR_BIND_ADDRESS` | 否 | `127.0.0.1` | 监听地址；生产勿直接绑定 `0.0.0.0` 对外网暴露 |
| `SPRING_BOOT_ADMIN_USERNAME` | 否 | `${MONITOR_SECURITY_USER:admin}` | **被监控服务**注册用的账号，无需在 monitor-server 进程配置 |
| `SPRING_BOOT_ADMIN_PASSWORD` | 否 | `${MONITOR_SECURITY_PASSWORD}` | **被监控服务**注册用的密码，无需在 monitor-server 进程配置 |

放行端点：`/favicon.ico`、`/assets/**`、`/error`、`/actuator/health`；其余全部要求认证。登录成功后强制回到监控首页，避免受保护资源触发错误分发后被保存到登录回跳地址，出现 `/error?continue` 白页。

`POST /instances` 是 SBA Client 的注册端点，客户端不会携带 CSRF token，因此仅对该路径豁免 CSRF；浏览器 UI 的其他写操作仍受 CSRF 保护（Cookie `XSRF-TOKEN`）。`/instances/{id}/events` 为 SSE GET，默认不做 CSRF 校验。

## 客户端接入

已配置 `spring.boot.admin.client.url` 的服务必须在**自身进程**提供注册凭据，否则会出现 `403 Forbidden from POST http://localhost:9000/instances`：

```yaml
spring:
  boot:
    admin:
      client:
        url: ${SPRING_BOOT_ADMIN_URL:http://localhost:9000}
        username: ${SPRING_BOOT_ADMIN_USERNAME:${MONITOR_SECURITY_USER:admin}}
        password: ${SPRING_BOOT_ADMIN_PASSWORD:${MONITOR_SECURITY_PASSWORD}}
```

当前仓库中已按此方式修正的配置：

- `mcdull-gateway`：`application-local.yml`、`application-test.yml`、`application-prod.yml`
- `system-bootstrap`：`application.yml`
- `blaze-bootstrap`：`application-local.yml`

`mcdull-devtools-portal`、`workflow-bootstrap`、`focus-bootstrap` 虽引入了 `mcdull-framework-starter-monitor`，但未配置 `client.url`，当前不会主动注册；如需接入监控，按上述片段补齐即可。

若被监控服务自身的 Actuator 也受 Spring Security 保护，还需要额外配置 `spring.boot.admin.client.metadata.user.name` / `user.password`，供 Admin Server 拉取端点数据；这与注册凭据是两组不同的账号。

启动：

```powershell
$env:MONITOR_SECURITY_PASSWORD = "change-me-12chars-plus"
$env:SPRING_BOOT_ADMIN_USERNAME = "admin"
$env:SPRING_BOOT_ADMIN_PASSWORD = $env:MONITOR_SECURITY_PASSWORD
# 浏览器访问 http://localhost:9000 并登录
```

## 最佳实践功能

1. **日志级别调整控制**
   - 通过监控界面可以动态调整应用的日志级别，无需重启应用
   - 支持调整不同包路径的日志级别

2. **暴露 JMX 接口**
   - 监控应用上下文信息
   - 数据处理场景
   - 监控线程池状态
   - 监控 JVM 运行状态

3. **实例发现**
   - 基于 Nacos 服务发现自动注册实例
   - `seata-server` 无健康检查能力，已排除

## 企业级演进路线

当前为阶段 1（本地认证 + 回环绑定）。后续建议：

- 阶段 2：接企业 IdP（OIDC/SAML），按 group 区分只读/管理员，补审计事件
- 阶段 3：监控平面网络隔离 + mTLS，凭据迁移到 Vault/K8s Secret

注意 SBA 的 `/instances/{id}/events` 是 SSE 长连接，前置 Ingress/代理需支持 `text/event-stream` 并关闭缓冲。
