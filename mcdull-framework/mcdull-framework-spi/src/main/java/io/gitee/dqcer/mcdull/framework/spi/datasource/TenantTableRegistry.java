package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 租户表注册表 SPI：声明哪些业务表需要公共层统一注入 tenant_id。
 *
 * <p>Provider: 各业务模块（默认实现由 starter-mysql 提供，覆盖既有 flow_* 表）；
 * Consumer: starter-mysql 的 TenantLineHandler。多个实现按 OR 组合，
 * 业务模块只需贡献一个 Bean 即可声明本模块受管表，无需改动框架层硬编码白名单。
 *
 * @author dqcer
 */
public interface TenantTableRegistry {

    /**
     * 指定表是否受租户行级隔离管辖。
     *
     * @param tableName SQL 中的表名（小写）
     * @return true 表示需注入 tenant_id 过滤与归属
     */
    boolean isTenantTable(String tableName);
}
