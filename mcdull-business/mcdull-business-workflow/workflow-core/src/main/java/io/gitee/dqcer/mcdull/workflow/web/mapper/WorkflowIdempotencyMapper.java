package io.gitee.dqcer.mcdull.workflow.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.gitee.dqcer.mcdull.workflow.model.entity.WorkflowIdempotencyEntity;

/**
 * 幂等守卫表访问，使用 MyBatis-Plus 内置 SQL，不引入自定义 XML。
 *
 * @author dqcer
 */
public interface WorkflowIdempotencyMapper extends BaseMapper<WorkflowIdempotencyEntity> {
}
