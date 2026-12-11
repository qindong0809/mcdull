package io.gitee.dqcer.mcdull.framework.mysql.config;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.AbstractDataSource;

import java.sql.Connection;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 路由数据源连接池生命周期：容器关闭与移除数据源时必须释放底层池。
 */
class RoutingDataSourceLifecycleTest {

    private final RoutingDataSource routing = new RoutingDataSource() {
    };

    @Test
    void destroyClosesAllPools() {
        PoolDouble master = new PoolDouble();
        PoolDouble tenant = new PoolDouble();
        routing.addDataSource("master", master);
        routing.addDataSource("tenant_1", tenant);

        routing.destroy();

        assertEquals(1, master.closeCount(), "默认池必须被关闭");
        assertEquals(1, tenant.closeCount(), "运行期创建的租户池必须被关闭");
        assertEquals(0, routing.dataSourceCount());
    }

    @Test
    void removeDataSourceClosesOnlyThatPool() {
        PoolDouble master = new PoolDouble();
        PoolDouble tenant = new PoolDouble();
        routing.addDataSource("master", master);
        routing.addDataSource("tenant_1", tenant);

        routing.removeDataSource("tenant_1");

        assertEquals(0, master.closeCount(), "未移除的池不能被关闭");
        assertEquals(1, tenant.closeCount());
        assertEquals(1, routing.dataSourceCount());
    }

    private static class PoolDouble extends AbstractDataSource implements AutoCloseable {

        private final AtomicInteger closed = new AtomicInteger();

        @Override
        public Connection getConnection() {
            throw new UnsupportedOperationException("测试替身不提供连接");
        }

        @Override
        public Connection getConnection(String username, String password) {
            throw new UnsupportedOperationException("测试替身不提供连接");
        }

        @Override
        public void close() {
            closed.incrementAndGet();
        }

        int closeCount() {
            return closed.get();
        }
    }
}
