package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 统一调度库连接描述符。
 *
 * <p>只描述连接参数，不持有 {@link javax.sql.DataSource}；连接池仍由消费方创建和销毁。
 * 密码在 SPI 层为运行时明文，远程传输与缓存中必须保持密文。</p>
 *
 * @param code            数据源稳定编码
 * @param scope           数据源用途
 * @param url             JDBC URL
 * @param username        数据库账号
 * @param password        运行时明文密码
 * @param driverClassName JDBC 驱动类
 * @author dqcer
 */
public record SchedulerRoutingDecision(String code,
                                       String scope,
                                       String url,
                                       String username,
                                       String password,
                                       String driverClassName) {
}
