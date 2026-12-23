package io.gitee.dqcer.mcdull.ticket.core.domain;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Formily Schema 服务端独立校验测试。
 */
class TicketFormSchemaTest {

    private static final String SCHEMA = "{\"type\":\"object\"," +
            "\"properties\":{" +
            "\"applyReason\":{\"type\":\"string\",\"title\":\"申请原因\",\"x-component\":\"Input\"}," +
            "\"quantity\":{\"type\":\"number\",\"title\":\"数量\",\"x-component\":\"InputNumber\"}" +
            "}," +
            "\"required\":[\"applyReason\"]}";

    @Test
    void validSchemaIsAccepted() {
        assertDoesNotThrow(() -> TicketFormSchema.assertValidSchema(SCHEMA));
    }

    @Test
    void invalidFieldCodeIsRejected() {
        String bad = "{\"type\":\"object\",\"properties\":{\"bad-code\":{\"type\":\"string\",\"x-component\":\"Input\"}}}";
        assertThrows(BusinessException.class, () -> TicketFormSchema.assertValidSchema(bad));
    }

    @Test
    void requiredFieldMissingIsRejected() {
        assertThrows(BusinessException.class,
                () -> TicketFormSchema.assertDataMatches(SCHEMA, "{\"quantity\":3}"));
    }

    @Test
    void typeMismatchIsRejected() {
        assertThrows(BusinessException.class,
                () -> TicketFormSchema.assertDataMatches(SCHEMA, "{\"applyReason\":\"需开通\",\"quantity\":\"abc\"}"));
    }

    @Test
    void validDataPasses() {
        assertDoesNotThrow(() -> TicketFormSchema.assertDataMatches(SCHEMA, "{\"applyReason\":\"需开通\",\"quantity\":3}"));
    }
}
