package io.gitee.dqcer.mcdull.framework.integration.config;

import io.gitee.dqcer.mcdull.framework.integration.annotation.IntegrationApi;

/**
 * 装配测试用的 {@code @IntegrationApi} 契约，供 {@link IntegrationClientRegistrar} 扫描注册。
 */
@IntegrationApi(name = "sample")
public interface SampleIntegrationApi {
}
