package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.IpRegionApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.IpRegionApiFallback;

/**
 * IP 归属地能力对外 RPC 接口。
 * <p>
 * 微服务模式下由消费方引入 system-starter，并通过 {@code @EnableSystemFeignClients}
 * 激活 Feign 代理；单体合并部署时直接使用 {@code IpRegionApiDefImpl} 的本地实现。
 *
 * @author dqcer
 * @since 2026-11-22
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "IpRegionApi", fallback = IpRegionApiFallback.class)
public interface IpRegionApi extends IpRegionApiDef {
}
