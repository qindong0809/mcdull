package io.gitee.dqcer.mcdull.assistant.api.service;

import io.gitee.dqcer.mcdull.assistant.api.constants.AssistantConstant;
import io.gitee.dqcer.mcdull.assistant.api.service.def.AssistantAdviceApiDef;
import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;

/**
 * AI 处理建议远程 Feign 客户端。
 */
@RpcClient(value = AssistantConstant.SERVICE_NAME, contextId = "AssistantAdviceApi")
public interface AssistantAdviceApi extends AssistantAdviceApiDef {
}
