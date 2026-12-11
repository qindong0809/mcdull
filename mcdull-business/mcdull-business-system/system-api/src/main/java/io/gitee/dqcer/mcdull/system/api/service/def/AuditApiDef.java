package io.gitee.dqcer.mcdull.system.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordQueryDTO;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordSaveDTO;
import io.gitee.dqcer.mcdull.system.api.model.vo.AuditRecordVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import jakarta.validation.Valid;

/**
 * 审计能力契约定义。
 *
 * <p>业务侧先用 AuditUtil 把领域对象转换成 comment 字符串，再通过本契约上报；
 * system 只负责归集存储与查询，不认识任何业务描述规则。</p>
 *
 * @author dqcer
 */
public interface AuditApiDef {

    /** 上报一条审计记录，返回审计主键 */
    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/audit/record")
    InnerResult<Integer> save(@RequestBody @Valid AuditRecordSaveDTO dto);

    /** 分页查询审计记录 */
    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/audit/page")
    InnerResult<PagedVO<AuditRecordVO>> queryPage(@RequestBody @Valid AuditRecordQueryDTO dto);
}
