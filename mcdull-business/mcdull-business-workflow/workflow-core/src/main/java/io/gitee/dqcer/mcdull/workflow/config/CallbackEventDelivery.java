package io.gitee.dqcer.mcdull.workflow.config;

import io.gitee.dqcer.mcdull.common.enums.ApplicationCode;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.exception.FeignBizException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider;
import io.gitee.dqcer.mcdull.framework.tag.EnvTagContext;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;
import io.gitee.dqcer.mcdull.workflow.core.application.EventDeliveryPort;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * 事件投递适配器：按 flowCode 前缀发现目标业务服务并回调统一端点。
 *
 * <p>依赖反转：workflow 不依赖任何业务 api，只依赖自己的契约与 Spring Cloud LoadBalancer。
 * 使用 {@code @LoadBalanced RestTemplate} 以服务名 URL 调用，经 TagLoadBalancer 完成染色路由；
 * 同时手动透传 X-Env-Tag 与 Same-Token，保证下游环境隔离与内部鉴权链路不断。</p>
 *
 * @author dqcer
 */
@Primary
@Component
public class CallbackEventDelivery implements EventDeliveryPort {

    private static final Logger log = LoggerFactory.getLogger(CallbackEventDelivery.class);

    private static final ParameterizedTypeReference<InnerResult<Boolean>> RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {};

    @Resource
    private RestTemplate restTemplate;
    @Resource
    private EnvTagContext envTagContext;
    @Resource
    private ObjectProvider<InternalCredentialProvider> credentialProvider;
    @Value("${mcdull.workflow.callback.scheme}")
    private String callbackScheme;

    @Override
    public boolean deliver(String tenantId, String eventType, String flowCode, String aggregateId, String payloadJson) {
        String appCode = ApplicationCode.prefixOf(flowCode);
        if (appCode == null || tenantId == null || tenantId.isBlank()) {
            LogHelp.error(log, "outbox deliver skipped: invalid route. tenantId={}, flowCode={}, eventType={}",
                    tenantId, flowCode, eventType);
            return false;
        }

        WorkflowEventDTO dto = new WorkflowEventDTO();
        dto.setTenantId(tenantId);
        dto.setEventType(eventType);
        dto.setAppCode(appCode);
        dto.setAggregateId(aggregateId);
        dto.setPayloadJson(payloadJson);

        // 服务名 URI 由 @LoadBalanced RestTemplate 解析，TagLoadBalancer 按 X-Env-Tag/TTL 选址；协议由组装根注入
        URI uri = UriComponentsBuilder.newInstance()
                .scheme(callbackScheme)
                .host(appCode + "-bootstrap")
                .path(WorkflowConstant.CALLBACK_PATH)
                .build()
                .toUri();
        try {
            LogHelp.info(log, "outbox deliver sending. app={}, flowCode={}, uri={}, event={}", appCode, flowCode, uri, dto);
            ResponseEntity<InnerResult<Boolean>> response = restTemplate.exchange(
                    uri, HttpMethod.POST, new HttpEntity<>(dto, buildHeaders(tenantId)), RESPONSE_TYPE);
            InnerResult<Boolean> body = response.getBody();
            boolean accepted = body != null && body.isOk() && Boolean.TRUE.equals(body.unwrapOrNull());
            if (!accepted) {
                LogHelp.error(log, "outbox deliver rejected by downstream. app={}, flowCode={}, response={}",
                        appCode, flowCode, body == null ? "null" : body.getMessage());
            }
            return accepted;
        } catch (RestClientException | FeignBizException ex) {
            LogHelp.error(log, "outbox deliver failed. app={}, flowCode={}, cause={}",
                    appCode, flowCode, ex.getMessage());
            return false;
        }
    }

    /**
     * 透传内部头：
     * - X-Env-Tag：Feign 拦截器只覆盖 Feign 调用，RestTemplate 需手动带上，下游过滤器据此写入 TTL
     * - Same-Token：/inner/** 鉴权凭证，确立内部信任边界
     * - tid：归属租户 ID，仅在 Same-Token 可信通道下被下游路由层采信
     */
    private HttpHeaders buildHeaders(String tenantId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaderConstants.TENANT_ID_HEADER, tenantId);
        String tag = envTagContext.getTag();
        if (tag != null && !tag.isEmpty()) {
            headers.set(EnvTagContext.HEADER_ENV_TAG, tag);
        }
        InternalCredentialProvider provider = credentialProvider.orderedStream().findFirst()
                .orElse(null);
        if (provider != null && provider.enabled()) {
            String credential = provider.credential();
            if (credential != null && !credential.isEmpty()) {
                headers.set(provider.headerName(), credential);
            }
        }
        return headers;
    }
}
