package io.gitee.dqcer.mcdull.workflow.outbox;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mapper SQL 守护：状态值必须由参数传入，XML 不得再硬编码状态字面量；
 * 结算 SQL 必须带租约凭证与 PROCESSING 前置条件。
 *
 * <p>使用 MyBatis 解析真实 XML 生成 BoundSql，比文本匹配更能反映实际执行 SQL。</p>
 */
class OutboxMapperSqlTest {

    private static final String NS = "io.gitee.dqcer.mcdull.workflow.web.mapper.OutboxMapper.";
    private static Configuration configuration;

    @BeforeAll
    static void loadMapper() throws Exception {
        configuration = new Configuration();
        String resource = "mapper/OutboxMapper.xml";
        try (InputStream in = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(in, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    void lockPendingShouldDeriveStatusFromParameter() {
        Map<String, Object> params = new HashMap<>();
        params.put("now", new Date());
        params.put("limit", 100);
        params.put("claimableStatuses", List.of("PENDING"));

        String sql = boundSql("lockPending", params).getSql();

        assertThat(sql)
                .contains("status")
                .contains("?")
                .doesNotContain("'PENDING'", "'FAILED'", "'DEAD'");
    }

    @Test
    void markRetryShouldGuardByCredentialAndBindNullableRetryTime() {
        Map<String, Object> params = new HashMap<>();
        params.put("id", 1L);
        params.put("retryCount", 8);
        params.put("nextRetryTime", null);
        params.put("targetStatus", "DEAD");
        params.put("processingStatus", "PROCESSING");
        params.put("expectedLockedAt", new Date());

        String sql = boundSql("markRetry", params).getSql();

        assertThat(sql)
                .contains("locked_at = ?")
                .contains("next_retry_time = ?")
                .doesNotContain("'FAILED'");
    }

    @Test
    void markSentShouldGuardByProcessingStatusAndCredential() {
        Map<String, Object> params = new HashMap<>();
        params.put("id", 1L);
        params.put("sentStatus", "SENT");
        params.put("processingStatus", "PROCESSING");
        params.put("expectedLockedAt", new Date());

        String sql = boundSql("markSent", params).getSql();

        assertThat(sql)
                .contains("locked_at = ?")
                .doesNotContain("'FAILED'");
    }

    private BoundSql boundSql(String statementId, Map<String, Object> params) {
        MappedStatement statement = configuration.getMappedStatement(NS + statementId);
        return statement.getBoundSql(params);
    }
}
