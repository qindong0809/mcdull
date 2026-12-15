package io.gitee.dqcer.mcdull.system.api.model.dto;

import io.gitee.dqcer.mcdull.system.api.model.vo.AuditRecordVO;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 审计契约测试：验证上报 DTO 的必填约束与契约 VO 的独立性。
 */
class AuditContractTest {

    private static final Validator VALIDATOR;

    static {
        try (ValidatorFactory factory = Validation.byDefaultProvider()
                .configure()
                .messageInterpolator(new ParameterMessageInterpolator())
                .buildValidatorFactory()) {
            VALIDATOR = factory.getValidator();
        }
    }

    @Test
    void saveDtoRequiresBizTypeOperationOperatorAndTime() {
        AuditRecordSaveDTO dto = new AuditRecordSaveDTO();
        dto.setCatalogCode("workflow");
        dto.setOperatorId(7);
        dto.setOperation(2);
        dto.setOperator("zhangsan");
        dto.setOperationTime(new Date());

        assertTrue(VALIDATOR.validate(dto).isEmpty());
    }

    @Test
    void saveDtoRejectsMissingRequiredFields() {
        AuditRecordSaveDTO dto = new AuditRecordSaveDTO();
        dto.setComment("变更内容");

        assertEquals(5, VALIDATOR.validate(dto).size());
    }

    @Test
    void applicationCodeIsOptional() {
        AuditRecordSaveDTO dto = new AuditRecordSaveDTO();
        dto.setCatalogCode("system:workflow:definition:edit");
        dto.setOperatorId(7);
        dto.setOperation(2);
        dto.setOperator("zhangsan");
        dto.setOperationTime(new Date());

        assertTrue(VALIDATOR.validate(dto).isEmpty(), "applicationCode 非必填，兼容旧调用方");

        dto.setApplicationCode("workflow");
        assertEquals("workflow", dto.getApplicationCode());
        assertTrue(VALIDATOR.validate(dto).isEmpty());
    }

    @Test
    void contractVoIsIndependentFromCommonAuditFieldDiff() {
        AuditRecordVO vo = new AuditRecordVO();
        vo.setId(1);
        vo.setCatalogCode("workflow");
        vo.setOperatorId(7);
        vo.setComment("角色更新");

        assertEquals(1, vo.getId());
        assertEquals("workflow", vo.getCatalogCode());
        assertEquals(7, vo.getOperatorId());
        assertEquals("角色更新", vo.getComment());
        for (java.lang.reflect.Field field : AuditRecordVO.class.getDeclaredFields()) {
            assertTrue(!field.getType().getName().startsWith("io.gitee.dqcer.mcdull.common"),
                    "契约 VO 不得引用 business-common 类型: " + field.getName());
        }
    }
}
