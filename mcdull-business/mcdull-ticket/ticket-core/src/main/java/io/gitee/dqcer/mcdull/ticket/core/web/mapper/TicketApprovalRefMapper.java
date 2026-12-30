package io.gitee.dqcer.mcdull.ticket.core.web.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketApprovalRefEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 审批实例关联 Mapper。
 */
public interface TicketApprovalRefMapper extends BaseMapper<TicketApprovalRefEntity> {

    /**
     * 回调反查：flow_instance_id 全局唯一，回调经内部 Same-Token 投递无租户上下文，
     * 必须绕过行级租户拦截，据此反查归属 tenantId 后再绑定上下文。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM tk_ticket_approval_ref WHERE flow_instance_id = #{flowInstanceId} AND del_flag = 0 LIMIT 1")
    TicketApprovalRefEntity selectByFlowInstanceId(@Param("flowInstanceId") String flowInstanceId);
}
