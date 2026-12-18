package io.gitee.dqcer.mcdull.system.core.web.def;

import cn.hutool.core.bean.BeanUtil;
import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordQueryDTO;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordSaveDTO;
import io.gitee.dqcer.mcdull.system.api.model.vo.AuditFieldDiffVO;
import io.gitee.dqcer.mcdull.system.api.model.vo.AuditRecordVO;
import io.gitee.dqcer.mcdull.system.api.service.AuditApi;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditRecord;
import io.gitee.dqcer.mcdull.system.core.model.dto.BizAuditQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.BizAuditVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditQueryService;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审计能力实现。
 *
 * <p>{@code @Primary}：单体模式下优先本地实现；{@code @RestController}：微服务模式暴露 HTTP 供 Feign 调用。
 * 本类只做契约 DTO ↔ core 模型的转换与委托，不承载业务规则。</p>
 *
 * @author dqcer
 */
@Primary
@RestController
public class AuditApiDefImpl implements AuditApi {

    @Resource
    private IBizAuditService bizAuditService;

    @Resource
    private IBizAuditQueryService bizAuditQueryService;

    @Override
    public InnerResult<Integer> save(AuditRecordSaveDTO dto) {
        AuditRecord record = AuditRecord.builder()
                .applicationCode(dto.getApplicationCode())
                .catalogCode(dto.getCatalogCode())
                .operation(IEnum.getByCode(OperationTypeEnum.class, dto.getOperation()))
                .bizIndex(dto.getBizIndex())
                .bizId(dto.getBizId())
                .comment(dto.getComment())
                .actor(AuditActor.of(dto.getOperatorId(), dto.getOperator()))
                .operationTime(dto.getOperationTime())
                .ext(dto.getExt())
                .build();
        return InnerResult.success(bizAuditService.record(record));
    }

    @Override
    public InnerResult<PagedVO<AuditRecordVO>> queryPage(AuditRecordQueryDTO dto) {
        BizAuditQueryDTO query = new BizAuditQueryDTO();
        query.setCatalogCode(dto.getCatalogCode());
        query.setOperation(dto.getOperation());
        query.setBizIndex(dto.getBizIndex());
        query.setOperator(dto.getOperator());
        query.setPageNum(dto.getPageNum());
        query.setPageSize(dto.getPageSize());
        query.setSortField(dto.getSortField());
        query.setSortOrder(dto.getSortOrder());

        PagedVO<BizAuditVO> page = bizAuditQueryService.queryPage(query);
        return InnerResult.success(toContractPage(page));
    }

    private static PagedVO<AuditRecordVO> toContractPage(PagedVO<BizAuditVO> page) {
        PagedVO<AuditRecordVO> result = new PagedVO<>();
        result.setTotal(page.getTotal());
        result.setPageSize(page.getPageSize());
        result.setTotalPage((int) page.getTotalPage());
        result.setPageNum(page.getPageNum());
        result.setList(page.getList().stream().map(AuditApiDefImpl::toContractVO).toList());
        return result;
    }

    private static AuditRecordVO toContractVO(BizAuditVO source) {
        AuditRecordVO vo = new AuditRecordVO();
        BeanUtil.copyProperties(source, vo, "diffList");
        List<AuditUtil.FieldDiff> diffs = source.getDiffList();
        if (diffs != null) {
            vo.setDiffList(diffs.stream().map(AuditApiDefImpl::toFieldDiffVO).toList());
        }
        return vo;
    }

    private static AuditFieldDiffVO toFieldDiffVO(AuditUtil.FieldDiff diff) {
        AuditFieldDiffVO vo = new AuditFieldDiffVO();
        vo.setFieldName(diff.getFieldName());
        vo.setBeforeValue(diff.getBeforeValue());
        vo.setAfterValue(diff.getAfterValue());
        return vo;
    }
}
