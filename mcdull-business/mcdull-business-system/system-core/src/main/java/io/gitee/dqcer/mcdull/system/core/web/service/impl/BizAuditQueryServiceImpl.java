package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.lang.Pair;
import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.LabelValueVO;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;
import io.gitee.dqcer.mcdull.system.core.model.dto.BizAuditQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditFieldEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.BizAuditVO;
import io.gitee.dqcer.mcdull.system.core.web.manager.ICommonManager;
import io.gitee.dqcer.mcdull.system.core.web.manager.IUserQueryManager;
import io.gitee.dqcer.mcdull.system.core.web.mapper.BizAuditMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditFieldService;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditQueryService;
import io.gitee.dqcer.mcdull.system.core.web.service.IMenuService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 业务审计查询与导出实现。
 */
@Service
public class BizAuditQueryServiceImpl implements IBizAuditQueryService {

    @Resource
    private BizAuditMapper bizAuditMapper;
    @Resource
    private IUserQueryManager userQueryManager;
    @Resource
    private IMenuService menuService;
    @Resource
    private ICommonManager commonManager;
    @Resource
    private IBizAuditFieldService bizAuditFieldService;

    private Page<BizAuditEntity> selectPage(BizAuditQueryDTO queryForm) {
        LambdaQueryWrapper<BizAuditEntity> query = Wrappers.lambdaQuery();
        query.like(StrUtil.isNotBlank(queryForm.getKeyword()), BizAuditEntity::getComment, queryForm.getKeyword());
        query.eq(queryForm.getOperation() != null, BizAuditEntity::getOperation, queryForm.getOperation());
        query.eq(StrUtil.isNotBlank(queryForm.getCatalogCode()), BizAuditEntity::getCatalogCode, queryForm.getCatalogCode());
        query.eq(StrUtil.isNotBlank(queryForm.getOperator()), BizAuditEntity::getOperator, queryForm.getOperator());
        query.eq(StrUtil.isNotBlank(queryForm.getBizIndex()), BizAuditEntity::getBizIndex, queryForm.getBizIndex());
        query.orderByDesc(BizAuditEntity::getOperationTime);
        return bizAuditMapper.selectPage(new Page<>(queryForm.getPageNum(), queryForm.getPageSize()), query);
    }

    @Transactional(readOnly = true)
    @Override
    public PagedVO<BizAuditVO> queryPage(BizAuditQueryDTO queryForm) {
        List<BizAuditVO> voList = new ArrayList<>();
        Page<BizAuditEntity> entityPage = this.selectPage(queryForm);
        List<BizAuditEntity> recordList = entityPage.getRecords();
        if (CollUtil.isNotEmpty(recordList)) {
            List<String> loginList = recordList.stream().map(BizAuditEntity::getOperator).collect(Collectors.toList());
            Map<String, String> nameMapByLoginName = userQueryManager.getNameMapByLoginName(loginList);
            List<LabelValueVO<String, String>> nameCodeList = menuService.getNameCodeList();
            Map<String, String> codeMap = nameCodeList.stream().collect(Collectors.toMap(LabelValueVO::getValue, LabelValueVO::getLabel));
            List<Integer> list = recordList.stream().map(BizAuditEntity::getId).collect(Collectors.toList());
            Map<Integer, List<BizAuditFieldEntity>> map = bizAuditFieldService.map(list);
            for (BizAuditEntity entity : recordList) {
                BizAuditVO vo = this.convertToVO(entity);
                vo.setCatalogName(codeMap.get(entity.getCatalogCode()));
                vo.setOperationName(IEnum.getTextByCode(OperationTypeEnum.class, entity.getOperation()));
                vo.setOperatorName(nameMapByLoginName.get(entity.getOperator()));
                if (OperationTypeEnum.ADD.getCode().equals(entity.getOperation())
                        || OperationTypeEnum.UPDATE.getCode().equals(entity.getOperation())) {
                    List<BizAuditFieldEntity> auditFieldList = map.get(vo.getId());
                    if (CollUtil.isNotEmpty(auditFieldList)) {
                        List<AuditUtil.FieldDiff> diffList = this.convertFieldDiff(auditFieldList);
                        String comment = AuditUtil.compareStr(diffList, OperationTypeEnum.UPDATE.getCode().equals(entity.getOperation()));
                        vo.setComment(comment);
                        diffList.sort(Comparator.comparingInt(AuditUtil.FieldDiff::getSortOrder));
                        vo.setDiffList(diffList);
                    }
                }
                voList.add(vo);
            }
        }
        return PageUtil.toPage(voList, entityPage);
    }

    @Override
    public boolean exportData(BizAuditQueryDTO dto) {
        commonManager.exportExcel(dto, this::queryPage, StrUtil.EMPTY, this.getTitleList());
        return true;
    }

    private List<Pair<String, Func1<BizAuditVO, ?>>> getTitleList() {
        return ListUtil.of(
                Pair.of("审计目录", BizAuditVO::getCatalogName),
                Pair.of("审计目录全称", BizAuditVO::getCatalogRootName),
                Pair.of("业务索引", BizAuditVO::getBizIndex),
                Pair.of("业务动作", BizAuditVO::getOperationName),
                Pair.of("业务内容", BizAuditVO::getComment),
                Pair.of("操作人", BizAuditVO::getOperator),
                Pair.of("操作时间", BizAuditVO::getOperationTime));
    }

    private List<AuditUtil.FieldDiff> convertFieldDiff(List<BizAuditFieldEntity> auditFieldList) {
        List<AuditUtil.FieldDiff> diffList = new ArrayList<>();
        for (BizAuditFieldEntity auditField : auditFieldList) {
            AuditUtil.FieldDiff diff = new AuditUtil.FieldDiff();
            diff.setBeforeValue(auditField.getOldValue());
            diff.setAfterValue(auditField.getNewValue());
            diff.setFieldName(auditField.getFieldName());
            diff.setSortOrder(auditField.getSortOrder());
            diffList.add(diff);
        }
        return diffList;
    }

    private BizAuditVO convertToVO(BizAuditEntity entity) {
        BizAuditVO vo = new BizAuditVO();
        vo.setId(entity.getId());
        vo.setCatalogCode(entity.getCatalogCode());
        vo.setBizIndex(entity.getBizIndex());
        vo.setOperation(entity.getOperation());
        vo.setComment(entity.getComment());
        vo.setOperatorId(entity.getOperatorId());
        vo.setOperator(entity.getOperator());
        vo.setOperationTime(entity.getOperationTime());
        return vo;
    }
}
