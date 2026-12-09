# workflow 回调使用指南

workflow 对外事件回调只有一条通道：`EventDeliveryPort`。流程事件写入 `flow_event_outbox`，由 `OutboxRelayTask` 每 10 秒领取并调用 `CallbackEventDelivery` 投递。

workflow 不依赖任何**其他业务**的 api：按 flowCode 前缀发现目标服务，回调统一端点；契约（DTO/路径/接口）都在 workflow-api 自己的包里。

## 事件类型

写入点在 `WorkflowApplicationServiceImpl`，事件类型是字符串常量：

| 事件 | 时机 |
|---|---|
| `PROCESS_STARTED` | 流程启动 |
| `TASK_CREATED` | 任务创建 |
| `TASK_COMPLETED` | 任务完成 |
| `TASK_URGED` | 催办 |
| `PROCESS_COMPLETED` | 流程完成 |
| `PROCESS_WITHDRAWN` | 流程撤回 |

`payloadJson` 是事件对象序列化结果，workflow 不解释其业务含义。

## flowCode 约定

格式：`{applicationCode}_{流程名}`，前缀必须是公共枚举 `ApplicationCode` 中的已知应用编码。

- 校验点：`FlowDefinitionServiceImpl.add()/updateById()`，非法前缀抛 `FLOW_CODE_PREFIX_INVALID`
- 解析：`ApplicationCode.prefixOf(flowCode)`
- 服务名约定：`{appCode}-bootstrap`（与 `spring.application.name` 一致）

## 业务接入

### 第一步：依赖 workflow-api

业务 bootstrap 引入：

```xml
<dependency>
    <groupId>${project.groupId}</groupId>
    <artifactId>workflow-api</artifactId>
    <version>${project.version}</version>
</dependency>
```

### 第二步：实现回调契约

业务模块实现 `WorkflowCallbackApiDef`（接口已声明 `@PostMapping(CALLBACK_PATH)` 与 `@Valid`）：

```java
@RestController
public class WorkflowCallbackController implements WorkflowCallbackApiDef {
    @Override
    public InnerResult<Boolean> onWorkflowEvent(WorkflowEventDTO dto) {
        // dto: eventType / appCode / aggregateId / payloadJson
        return InnerResult.success(true);   // 处理成功返回 true
    }
}
```

无需重复写 `@PostMapping`。端点受 `/inner/**` Same-Token 保护，无需业务自行鉴权。

## workflow 侧投递

`CallbackEventDelivery`（`@Primary`）已实现动态发现：

```text
flowCode → prefixOf → appCode → http://{appCode}-bootstrap/inner/workflow/callback
        → @LoadBalanced RestTemplate → TagLoadBalancer 染色选址
        → POST (携带 X-Env-Tag + Same-Token) → InnerResult<Boolean>
```

## 约束

- **必须幂等**：投递是 at-least-once，崩溃残留会重投。业务按 `aggregateId + eventType` 去重
- **必须快速返回**：`deliver()` 在 relay 任务线程同步执行，耗时操作转异步
- **禁止回写 workflow 表**：回调是消费端，事件落库是唯一真相源

