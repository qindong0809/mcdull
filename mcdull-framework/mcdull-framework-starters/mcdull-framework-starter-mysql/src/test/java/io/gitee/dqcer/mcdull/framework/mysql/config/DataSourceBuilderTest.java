package io.gitee.dqcer.mcdull.framework.mysql.config;

import com.alibaba.druid.pool.DruidDataSource;
import io.gitee.dqcer.mcdull.framework.mysql.Database;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 动态数据源 JDBC URL 拼接：区分查询串起始符，避免把参数拼进库名。
 */
class DataSourceBuilderTest {

    @Test
    void shouldUseQuestionMarkWhenTenantUrlHasNoQuery() {
        assertEquals("jdbc:mysql://192.168.1.171:3306/tenant_3?allowMultiQueries=true",
                urlOf("jdbc:mysql://192.168.1.171:3306/tenant_3", null));
    }

    @Test
    void shouldUseAmpersandWhenUrlAlreadyHasQuery() {
        assertEquals("jdbc:mysql://192.168.1.171:3306/tenant_3?useUnicode=true&allowMultiQueries=true",
                urlOf("jdbc:mysql://192.168.1.171:3306/tenant_3?useUnicode=true", null));
    }

    @Test
    void shouldHandleUrlSuffixWithAndWithoutSeparator() {
        assertEquals("jdbc:mysql://192.168.1.171:3306/tenant_3?useSSL=false&allowMultiQueries=true",
                urlOf("jdbc:mysql://192.168.1.171:3306/tenant_3", "useSSL=false"));
        assertEquals("jdbc:mysql://192.168.1.171:3306/tenant_3?useSSL=false&allowMultiQueries=true",
                urlOf("jdbc:mysql://192.168.1.171:3306/tenant_3", "?useSSL=false"));
        assertEquals("jdbc:mysql://192.168.1.171:3306/tenant_3?useUnicode=true&useSSL=false&allowMultiQueries=true",
                urlOf("jdbc:mysql://192.168.1.171:3306/tenant_3?useUnicode=true", "&useSSL=false"));
    }

    private String urlOf(String baseUrl, String urlSuffix) {
        DataSourceProperties properties = new DataSourceProperties();
        properties.setMaxActive(1);
        properties.setTimeBetweenEvictionRunsMillis(60000);
        properties.setMinEvictableIdleTimeMillis(300000);
        properties.setUrlSuffix(urlSuffix);
        Database database = new Database();
        database.setUrl(baseUrl);
        DruidDataSource ds = DataSourceBuilder.convertDruid(properties, database);
        try {
            return ds.getRawJdbcUrl();
        } finally {
            ds.close();
        }
    }
}
