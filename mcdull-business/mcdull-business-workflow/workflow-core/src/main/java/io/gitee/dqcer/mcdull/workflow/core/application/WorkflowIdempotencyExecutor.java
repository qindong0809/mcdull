package io.gitee.dqcer.mcdull.workflow.core.application;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.workflow.api.enums.WorkflowCodeEnum;
import io.gitee.dqcer.mcdull.workflow.model.entity.WorkflowIdempotencyEntity;
import io.gitee.dqcer.mcdull.workflow.web.mapper.WorkflowIdempotencyMapper;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.util.Collections;
import java.util.Date;
import java.util.HexFormat;
import java.util.function.Function;

/**
 * 工作流请求幂等执行器。
 *
 * <p>负责"算摘要 → 查重放 → 执行业务 → 回填结果"的用例编排。
 * 本组件不加事务注解，事务由调用方管理，避免跨聚合事务边界。</p>
 *
 * @author dqcer
 * @since 2026-12-07
 */
@Component
public class WorkflowIdempotencyExecutor {

    @Resource
    private WorkflowIdempotencyMapper idempotencyMapper;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 无幂等键时直接执行业务，避免空键占用幂等记录。
     */
    public <T, E> T execute(Function<E, T> action, E dto,
                            String requestId, Class<T> resultType) {
        if (StrUtil.isBlank(requestId)) {
            return action.apply(dto);
        }
        String hash = requestHash(dto);
        T cached = replayRequest(requestId, hash, resultType);
        if (cached != null) {
            return cached;
        }
        T result = action.apply(dto);
        completeRequest(requestId, result);
        return result;
    }

    private <E> String requestHash(E dto) {
        try {
            JsonNode node = objectMapper.valueToTree(dto);
            if (node instanceof ObjectNode) {
                ((ObjectNode) node).remove("traceId");
            }
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(objectMapper.writeValueAsBytes(node));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new BusinessException(WorkflowCodeEnum.ENGINE_ERROR);
        }
    }

    private <T> T replayRequest(String requestId, String hash, Class<T> resultType) {
        WorkflowIdempotencyEntity row = new WorkflowIdempotencyEntity();
        row.setId(IdUtil.getSnowflakeNextId());
        row.setTenantId(currentTenant());
        row.setBizType("REQUEST");
        row.setBizKey(requestId);
        row.setRequestHash(hash);
        row.setStatus("PROCESSING");
        row.setExpireAt(DateUtil.offsetHour(new Date(), 24));
        try {
            idempotencyMapper.insert(row);
            return null;
        } catch (DuplicateKeyException e) {
            WorkflowIdempotencyEntity exists = idempotencyMapper.selectOne(requestQuery(requestId));
            if (exists == null || !hash.equals(exists.getRequestHash())) {
                throw new BusinessException(WorkflowCodeEnum.IDEMPOTENCY_KEY_REUSE);
            }
            if (!"SUCCESS".equals(exists.getStatus()) || StrUtil.isBlank(exists.getResponseJson())) {
                throw new BusinessException(WorkflowCodeEnum.CONCURRENT_CONFLICT);
            }
            try {
                return objectMapper.readValue(exists.getResponseJson(), resultType);
            } catch (JsonProcessingException ex) {
                throw new BusinessException(WorkflowCodeEnum.ENGINE_ERROR);
            }
        }
    }

    private void completeRequest(String requestId, Object result) {
        WorkflowIdempotencyEntity update = new WorkflowIdempotencyEntity();
        update.setStatus("SUCCESS");
        update.setResponseJson(json(result));
        idempotencyMapper.update(update, requestQuery(requestId));
    }

    private LambdaQueryWrapper<WorkflowIdempotencyEntity> requestQuery(String requestId) {
        return Wrappers.lambdaQuery(WorkflowIdempotencyEntity.class)
                .eq(WorkflowIdempotencyEntity::getTenantId, currentTenant())
                .eq(WorkflowIdempotencyEntity::getBizType, "REQUEST")
                .eq(WorkflowIdempotencyEntity::getBizKey, requestId);
    }

    private String currentTenant() {
        var session = UserContextHolder.getSession();
        return session == null || session.getTenantId() == null
                ? "0" : String.valueOf(session.getTenantId());
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Collections.emptyMap() : value);
        } catch (Exception e) {
            throw new BusinessException(WorkflowCodeEnum.ENGINE_ERROR);
        }
    }
}
