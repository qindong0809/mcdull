package io.gitee.dqcer.mcdull.system.starter.tenant;

import io.gitee.dqcer.mcdull.framework.base.exception.FeignBizException;
import io.gitee.dqcer.mcdull.framework.base.exception.FeignServiceErrorException;
import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteTenantDataSourceInfoVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantRoutingDecisionVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantTaskDataSourceVO;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 租户路由 SPI 适配器：缓存 + system-feign 回源。
 * <p>
 * 任何解析失败都抛 {@link TenantRoutingException}，禁止返回 null，
 * 禁止把「无独立数据源」当作静默降级为 master 的理由。
 *
 * @author dqcer
 */
public class TenantDataSourceFeignResolver implements TenantDataSourceResolver {

    private static final Logger log = LoggerFactory.getLogger(TenantDataSourceFeignResolver.class);

    /** 单次路由决策缓存 key 前缀 */
    private static final String CACHE_TENANT_ROUTE = "tenant:route:";

    /** 缓存过期时间（秒） */
    private static final long CACHE_EXPIRE = 300L;

    @Resource
    private TenantDataSourceApi tenantDataSourceApi;

    @Resource
    private ICache cache;

    @Resource
    private DataSourceCipher dataSourceCipher;

    @Override
    public TenantRoutingDecision resolveRouting(String userId, Integer tenantId, Boolean administratorFlag) {
        if (tenantId == null || tenantId <= 0) {
            return new TenantRoutingDecision(false, null);
        }

        String safeUserId = userId == null ? "" : userId;
        boolean admin = Boolean.TRUE.equals(administratorFlag);
        String cacheKey = CACHE_TENANT_ROUTE + safeUserId + ":" + tenantId + ":" + admin;

        TenantRoutingDecisionVO cached;
        try {
            cached = cache.getPrefixed(cacheKey, TenantRoutingDecisionVO.class);
        } catch (RuntimeException ex) {
            LogHelp.error(log, "读取租户路由缓存失败，拒绝请求. userId={}, tid={}", safeUserId, tenantId, ex);
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE, ex);
        }

        if (cached == null) {
            cached = loadRoutingFromRemote(safeUserId, tenantId, admin);
            if (cached != null && Boolean.TRUE.equals(cached.getAuthorized()) && cached.getDataSource() != null) {
                try {
                    // 只缓存成功决策；缓存中的数据源密码仍是密文
                    cache.putPrefixed(cacheKey, cached, CACHE_EXPIRE);
                } catch (RuntimeException ex) {
                    LogHelp.warn(log, "写入租户路由缓存失败，继续本次请求. userId={}, tid={}, cause={}",
                            safeUserId, tenantId, ex.getMessage());
                }
            }
        }

        if (cached == null || !Boolean.TRUE.equals(cached.getAuthorized())) {
            return new TenantRoutingDecision(false, null);
        }

        TenantRoutingDecision.DataSource ds = decryptAndValidate(cached.getDataSource(), tenantId);
        return new TenantRoutingDecision(true, ds, isolationModeOf(cached.getIsolationMode()));
    }

    @Override
    public Map<Integer, TenantRoutingDecision> resolveForTasks(String applicationCode) {
        InnerResult<List<TenantTaskDataSourceVO>> result;
        try {
            result = tenantDataSourceApi.getDataSourceForTasks(applicationCode);
        } catch (RuntimeException ex) {
            LogHelp.error(log, "批量解析租户数据源失败，本轮跳过. app={}, cause={}", applicationCode, ex.getMessage(), ex);
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE, ex);
        }
        if (result == null || !result.isOk()) {
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE);
        }
        List<TenantTaskDataSourceVO> sources = result.unwrapOrNull();
        if (sources == null || sources.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Integer, TenantRoutingDecision> decisions = new LinkedHashMap<>();
        for (TenantTaskDataSourceVO source : sources) {
            if (source == null || source.getTenantId() == null) {
                continue;
            }
            try {
                TenantRoutingDecision.DataSource ds = decryptAndValidate(source);
                decisions.put(source.getTenantId(),
                        new TenantRoutingDecision(true, ds, isolationModeOf(source.getIsolationMode())));
            } catch (TenantRoutingException ex) {
                // 单租户数据源异常不影响同批其余租户
                LogHelp.error(log, "租户数据源校验失败，跳过该租户. tenantId={}, cause={}",
                        source.getTenantId(), ex.getMessage());
            }
        }
        return decisions;
    }

    private TenantRoutingDecision.DataSource decryptAndValidate(TenantTaskDataSourceVO source) {
        Integer tenantId = source.getTenantId();
        String expectedKey = expectedKey(tenantId, source.getIsolationMode());
        if (!expectedKey.equals(source.getKey())
                || isBlank(source.getUrl())
                || isBlank(source.getUsername())
                || isBlank(source.getPassword())) {
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }

        String plainPassword;
        try {
            plainPassword = dataSourceCipher.decrypt(source.getPassword());
        } catch (Exception ex) {
            LogHelp.error(log, "任务数据源密码解密失败. tenantId={}", tenantId, ex);
            throw new TenantRoutingException(TenantCode.DS_DECRYPT_FAILED, ex);
        }
        if (isBlank(plainPassword)) {
            throw new TenantRoutingException(TenantCode.DS_DECRYPT_FAILED);
        }
        return new TenantRoutingDecision.DataSource(
                expectedKey, tenantId, source.getUrl(), source.getUsername(), plainPassword);
    }

    @Override
    public TenantRoutingDecision resolveForInternal(Integer tenantId) {
        if (tenantId == null || tenantId <= 0) {
            throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
        }
        InnerResult<TenantRoutingDecisionVO> result;
        try {
            result = tenantDataSourceApi.getDataSourceForInternal(tenantId);
        } catch (RuntimeException ex) {
            LogHelp.error(log, "内部通道解析租户数据源失败，fail-closed. tenantId={}", tenantId, ex);
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE, ex);
        }
        if (result == null || !result.isOk()) {
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE);
        }
        TenantRoutingDecisionVO vo = result.unwrap();
        if (vo == null || !Boolean.TRUE.equals(vo.getAuthorized()) || vo.getDataSource() == null) {
            throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
        }
        TenantRoutingDecision.DataSource ds = decryptAndValidate(vo.getDataSource(), tenantId);
        return new TenantRoutingDecision(true, ds, isolationModeOf(vo.getIsolationMode()));
    }

    private TenantRoutingDecisionVO loadRoutingFromRemote(String userId, Integer tenantId, boolean admin) {
        try {
            InnerResult<TenantRoutingDecisionVO> result = tenantDataSourceApi.getDataSourceRouting(userId, tenantId, admin);
            if (result == null) {
                throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE);
            }
            TenantRoutingDecisionVO vo = result.unwrap();
            if (vo == null) {
                throw new TenantRoutingException(TenantCode.DS_INVALID);
            }
            return vo;
        } catch (FeignBizException e) {
            if (isForbidden(e)) {
                return deniedDecision();
            }
            LogHelp.error(log, "租户路由解析被上游拒绝，按依赖失败处理. userId={}, tid={}", userId, tenantId, e);
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE, e);
        } catch (FeignServiceErrorException e) {
            LogHelp.error(log, "租户路由返回数据异常，拒绝请求. userId={}, tid={}", userId, tenantId, e);
            throw new TenantRoutingException(TenantCode.DS_INVALID, e);
        } catch (TenantRoutingException e) {
            throw e;
        } catch (RuntimeException e) {
            LogHelp.error(log, "解析租户路由失败，拒绝请求. userId={}, tid={}", userId, tenantId, e);
            throw new TenantRoutingException(TenantCode.DS_UNAVAILABLE, e);
        }
    }

    private boolean isForbidden(FeignBizException e) {
        InnerResult<?> result = e.getResult();
        return result != null && Integer.valueOf(403).equals(result.getCode());
    }

    private TenantRoutingDecisionVO deniedDecision() {
        TenantRoutingDecisionVO vo = new TenantRoutingDecisionVO();
        vo.setAuthorized(false);
        return vo;
    }

    /**
     * 复制缓存对象后解密并校验，避免改写缓存中的密文对象。
     */
    private TenantRoutingDecision.DataSource decryptAndValidate(RemoteTenantDataSourceInfoVO cached, Integer tenantId) {
        if (cached == null || !tenantId.equals(cached.getTenantId())) {
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }
        String expectedKey = expectedKey(tenantId, cached.getIsolationMode());
        if (!expectedKey.equals(cached.getKey())
                || isBlank(cached.getUrl())
                || isBlank(cached.getUsername())
                || isBlank(cached.getPassword())) {
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }

        String plainPassword;
        try {
            plainPassword = dataSourceCipher.decrypt(cached.getPassword());
        } catch (Exception ex) {
            LogHelp.error(log, "租户数据源密码解密失败，拒绝请求. tenantId={}", tenantId, ex);
            throw new TenantRoutingException(TenantCode.DS_DECRYPT_FAILED, ex);
        }
        if (isBlank(plainPassword)) {
            throw new TenantRoutingException(TenantCode.DS_DECRYPT_FAILED);
        }

        return new TenantRoutingDecision.DataSource(
                expectedKey,
                tenantId,
                cached.getUrl(),
                cached.getUsername(),
                plainPassword);
    }

    /**
     * 兼容旧缓存缺省 isolationMode；非法 code 一律 fail-closed。
     */
    private int isolationModeOf(Integer code) {
        return code == null
                ? TenantRoutingDecision.ISOLATION_DATABASE
                : TenantIsolationMode.ofCode(code).getCode();
    }

    /** 按隔离模式计算期望 lookupKey：ROW 模式所有租户共用 row_shared，DATABASE 模式为 tenant_{id} */
    private String expectedKey(Integer tenantId, Integer isolationMode) {
        return isolationModeOf(isolationMode) == TenantRoutingDecision.ISOLATION_ROW
                ? TenantRoutingDecision.ROW_SHARED_KEY
                : "tenant_" + tenantId;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
