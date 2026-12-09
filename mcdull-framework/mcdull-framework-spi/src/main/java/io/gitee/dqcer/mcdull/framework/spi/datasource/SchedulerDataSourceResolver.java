package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 统一调度库数据源解析 SPI。
 *
 * <p>Provider：system-core 的本地实现 / system-starter 的 Feign 适配器。
 * Consumer：starter-scheduler 的 {@code SchedulerDataSourceProvider}。</p>
 *
 * <p>system 是连接信息的唯一事实源，消费方不得读取本地连接串或扫描容器中的
 * {@code DataSource} Bean。任何解析失败都必须 fail-fast。</p>
 *
 * @author dqcer
 */
public interface SchedulerDataSourceResolver {

    /** 统一调度库在 system 侧的稳定编码 */
    String PLATFORM_SCHEDULER_CODE = "platform-scheduler";

    default boolean enabled() {
        return true;
    }

    /**
     * 按稳定编码解析调度库连接描述符。
     *
     * @param datasourceCode 数据源稳定编码
     * @return 连接描述符；不得返回 null，失败必须抛异常
     */
    SchedulerRoutingDecision resolve(String datasourceCode);

    /** 未配置实现时的空实现：误用直接暴露错误，禁止静默降级 */
    SchedulerDataSourceResolver NOOP = new SchedulerDataSourceResolver() {
        @Override
        public boolean enabled() {
            return false;
        }

        @Override
        public SchedulerRoutingDecision resolve(String datasourceCode) {
            throw new IllegalStateException("NOOP SchedulerDataSourceResolver must not be used");
        }
    };
}
