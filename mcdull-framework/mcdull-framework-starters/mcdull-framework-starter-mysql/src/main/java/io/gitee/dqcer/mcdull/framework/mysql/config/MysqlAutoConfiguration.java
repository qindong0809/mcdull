package io.gitee.dqcer.mcdull.framework.mysql.config;


import com.alibaba.druid.spring.boot3.autoconfigure.properties.DruidStatProperties;
import com.alibaba.druid.support.jakarta.StatViewServlet;
import com.alibaba.druid.support.jakarta.WebStatFilter;
import com.alibaba.druid.util.Utils;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataChangeRecorderInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.IUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.aspect.DataSourceAspect;
import io.gitee.dqcer.mcdull.framework.mysql.context.DataSourceContextPropagator;
import io.gitee.dqcer.mcdull.framework.mysql.interceptor.DynamicDatasourceInterceptor;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DruidConsoleGuard;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DruidConsoleProperties;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingMode;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.mysql.service.TenantTaskExecutor;
import io.gitee.dqcer.mcdull.framework.spi.AsyncContextPropagator;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import jakarta.annotation.Resource;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import jakarta.servlet.*;
import org.apache.ibatis.session.SqlSessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 自动配置
 *
 * @author dqcer
 * @since 2021/10/09
 */
@EnableTransactionManagement
@Configuration
@Import(GlobalDataSourceConfiguration.class)
@EnableConfigurationProperties({DataSourceProperties.class, TenantRoutingProperties.class,
        DruidConsoleProperties.class})
public class MysqlAutoConfiguration {

    private static final Set<String> TENANT_TABLES = Set.of(
            "flow_definition", "flow_node", "flow_skip", "flow_instance",
            "flow_task", "flow_his_task", "flow_user", "flow_event_outbox");

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    @Resource
    private ApplicationContext context;
    @Resource
    private DataSource dataSource;
    @Value("${mcdull.tenant.enabled:true}")
    private boolean tenantEnabled;

    /**
     * 调整 SqlSessionFactory 为 MyBatis-Plus 的 SqlSessionFactory
     *
     * @return {@link MybatisSqlSessionFactoryBean}
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean
    public SqlSessionFactory sqlSessionFactoryBean() throws Exception {
        MybatisSqlSessionFactoryBean mybatisSqlSessionFactoryBean = new MybatisSqlSessionFactoryBean();
        PathMatchingResourcePatternResolver patternResolver = new PathMatchingResourcePatternResolver();
        mybatisSqlSessionFactoryBean.setMapperLocations(patternResolver
                .getResources("classpath*:mapper/**/*.xml"));
        mybatisSqlSessionFactoryBean.setDataSource(dataSource);
        GlobalConfig config = new GlobalConfig();
        config.setMetaObjectHandler(metaObjectHandlerConfig());
        config.setBanner(false);
        config.setIdentifierGenerator(idGenerator());
        mybatisSqlSessionFactoryBean.setGlobalConfig(config);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.addInterceptor(mybatisPlusInterceptor());
        mybatisSqlSessionFactoryBean.setConfiguration(configuration);

        return mybatisSqlSessionFactoryBean.getObject();
    }

    @Bean
    public IdentifierGenerator idGenerator() {
        LogHelp.info(log, "idGenerator init...");
        return new CustomIdGenerator();
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        if (tenantEnabled) {
            TenantLineInnerInterceptor tenantLineInterceptor = new TenantLineInnerInterceptor();
            tenantLineInterceptor.setTenantLineHandler(tenantLineHandler());
            interceptor.addInnerInterceptor(tenantLineInterceptor);
        }
        DynamicTableNameInnerInterceptor dynamicTableNameInnerInterceptor = new DynamicTableNameInnerInterceptor();
        dynamicTableNameInnerInterceptor.setTableNameHandler(((sql, tableName) -> {
            // 获取参数方法
            return tableName;
        }));

        // 分页插件
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        // 防止全部更新删除
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());
        // SQL规范检查
//        interceptor.addInnerInterceptor(new IllegalSQLInnerInterceptor());
        // 数据变更记录（数据审计）
//        interceptor.addInnerInterceptor(new DataChangeRecorderInnerInterceptor(context));
        interceptor.addInnerInterceptor(new DataChangeRecorderInnerInterceptor());
        return interceptor;
    }

    private TenantLineHandler tenantLineHandler() {
        return new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                IUserSession session = UserContextHolder.current();
                Integer tenantId = session == null ? null : session.getTenantId();
                return new LongValue(tenantId == null ? 0L : tenantId.longValue());
            }

            @Override
            public String getTenantIdColumn() {
                return "tenant_id";
            }

            @Override
            public boolean ignoreTable(String tableName) {
                return !TENANT_TABLES.contains(tableName == null ? "" : tableName.toLowerCase());
            }
        };
    }

    @Bean
    public MybatisMetaObjectHandlerConfig metaObjectHandlerConfig() {
        return new MybatisMetaObjectHandlerConfig();
    }

    /**
     * 动态数据源切面处理
     *
     * @return {@link DataSourceAspect}
     */
    @Bean
    public DataSourceAspect dataSourceAspect() {
        return new DataSourceAspect();
    }

    /**
     * 租户数据源 MVC 拦截器。
     * <p>
     * OFF / METADATA 模式沿用原行为；TENANT 模式由请求头 tid 经授权校验后，
     * 由 SPI 解析租户数据源（缓存 + system-feign）并切换，任何失败都 fail-closed。
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnProperty(name = "spring.datasource.tenant-routing-enabled", havingValue = "true", matchIfMissing = true)
    static class TenantRoutingInterceptorConfiguration {

        @Bean
        public DynamicDatasourceInterceptor dynamicDatasourceInterceptor(
                SwitchableDataSource switchableDataSource,
                DataSourceProperties dataSourceProperties,
                TenantRoutingProperties tenantRoutingProperties,
                ObjectProvider<TenantDataSourceResolver> resolverProvider) {
            return new DynamicDatasourceInterceptor(
                    switchableDataSource, dataSourceProperties, tenantRoutingProperties, resolverProvider);
        }

        @Bean
        public WebMvcConfigurer tenantRoutingWebMvcConfigurer(DynamicDatasourceInterceptor interceptor) {
            return new WebMvcConfigurer() {
                @Override
                public void addInterceptors(InterceptorRegistry registry) {
                    registry.addInterceptor(interceptor).addPathPatterns("/**");
                }
            };
        }
    }

    /**
     * TENANT 模式启动期守护：禁止 master 兜底、禁止关闭租户拦截器。
     */
    @Bean
    public ApplicationRunner tenantRoutingStartupCheck(
            TenantRoutingProperties routingProperties,
            DataSourceProperties dataSourceProperties,
            ObjectProvider<TenantDataSourceResolver> resolverProvider,
            @Value("${spring.datasource.tenant-routing-enabled:true}") boolean tenantRoutingEnabled) {
        return args -> {
            boolean enabled = resolverProvider.orderedStream().findFirst()
                    .map(TenantDataSourceResolver::enabled)
                    .orElse(false);
            TenantRoutingMode mode = routingProperties.getMode();
            if (mode == null) {
                mode = enabled ? TenantRoutingMode.TENANT : TenantRoutingMode.OFF;
            }
            if (mode != TenantRoutingMode.TENANT) {
                return;
            }
            if (!enabled) {
                throw new IllegalStateException("TENANT mode requires TenantDataSourceResolver");
            }
            if (!tenantRoutingEnabled) {
                throw new IllegalStateException(
                    "TENANT mode requires spring.datasource.tenant-routing-enabled=true");
            }
            if (routingProperties.isMasterGuard()
                    && dataSourceProperties.getUrl() != null
                    && !dataSourceProperties.getUrl().isBlank()) {
                throw new IllegalStateException(
                    "TENANT mode must not configure spring.datasource.url as routing fallback");
            }
        };
    }

    /**
     * 数据源路由栈随 @Async 线程池一起传递
     *
     * @return {@link AsyncContextPropagator}
     */
    @Bean
    public AsyncContextPropagator dataSourceContextPropagator() {
        return new DataSourceContextPropagator();
    }

    /**
     * 通过getConnection()根据查找lookup key键对不同目标数据源的调用的实现
     *
     * @param dataSourceProperties 数据源属性
     * @return {@link RoutingDataSource}
     */
//    @Bean
//    public RoutingDataSource routingDataSource(DataSourceProperties dataSourceProperties) {
//        RoutingDataSource routingDataSource = new GlobalDataRoutingDataSource();
        //  默认数据源
//        DataSource dataSource = DataSourceBuilder.builder(dataSourceProperties);
//        DataSource wrapDataSource = this.wrapDataSource(dataSource);
//        if (wrapDataSource != null) {
//            routingDataSource.setDefaultTargetDataSource(wrapDataSource);
//        }
//        //  其它数据源集
//        routingDataSource.setTargetDataSources(multipleDataSources());
//        return routingDataSource;
//    }

    /**
     * 包装数据源
     * 将DataSource对象包装成第三方代理,处理分布式事务，比如用到seata，DataSource 包装成 DataSourceProxy
     *
     * @param dataSource 数据源
     * @return {@link DataSource}
     */
//    private DataSource wrapDataSource(DataSource dataSource) {
//        // TODO: 2021/10/9
//        return dataSource;
//    }

    /**
     * 多个数据源 DataSourceBuilder.builder(从配置文件/数据库加载其它数据源)
     *
     * @return {@link Map}
     */
//    private Map<Object, Object> multipleDataSources() {
//        // TODO: 2021/10/9
//        return new HashMap<>(2);
//    }

    @Bean
    public PlatformTransactionManager transactionManager() {
        return new DataSourceTransactionManager(dataSource);
    }

    /**
     * 后台任务的受控切库执行器。与请求侧拦截器共同构成两个合法切库入口，
     * 业务批量任务不直接接触 DynamicContextHolder。
     */
    @Bean
    @ConditionalOnMissingBean
    public TenantTaskExecutor tenantTaskExecutor(
            ObjectProvider<TenantDataSourceResolver> resolverProvider,
            SwitchableDataSource switchableDataSource,
            DataSourceProperties dataSourceProperties) {
        return new TenantTaskExecutor(resolverProvider, switchableDataSource, dataSourceProperties);
    }

    /**
     * Druid 监控控制台。
     * <p>默认不注册；开启时必须满足 {@link DruidConsoleGuard} 的全部约束：
     * 非空密码、明确来源白名单、生产环境需显式放行。
     *
     * @param druidConsole 控制台配置
     * @param environment  运行环境（用于判定是否生产）
     * @return {@link ServletRegistrationBean}
     */
    @ConditionalOnProperty(prefix = "mcdull.datasource.druid-console", name = "enabled", havingValue = "true")
    @Bean
    public ServletRegistrationBean<StatViewServlet> statViewServlet(DruidConsoleProperties druidConsole,
                                                                    Environment environment) {
        DruidConsoleGuard.validate(druidConsole, environment.getActiveProfiles());
        LogHelp.info(log, "Druid 控制台已开启，allow={}, user={}", druidConsole.getAllow(), druidConsole.getLoginUser());
        ServletRegistrationBean<StatViewServlet> bean = new ServletRegistrationBean<>(new StatViewServlet(), "/druid/*");

        Map<String, String> initParams = new HashMap<>(16);
        initParams.put("loginUsername", druidConsole.getLoginUser());
        initParams.put("loginPassword", druidConsole.getLoginPassword());
        // 不再使用空字符串（= 不限来源），只接受明确的来源列表
        initParams.put("allow", druidConsole.getAllow());
        bean.setInitParameters(initParams);

        return bean;
    }

    /**
     * 控制台开启时才注册 URI 统计过滤器，避免默认给全部请求挂一层统计。
     *
     * @return {@link FilterRegistrationBean}
     */
    @ConditionalOnProperty(prefix = "mcdull.datasource.druid-console", name = "enabled", havingValue = "true")
    @Bean
    public FilterRegistrationBean<WebStatFilter> webStaticFilter() {
        FilterRegistrationBean<WebStatFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new WebStatFilter());
        // 设置过滤器过滤路径
        bean.addUrlPatterns("/*");
        Map<String, String> initParams = new HashMap<>(16);
        // 这些东西不进行统计
        initParams.put("exclusions", "*.js,*.gif,*.jpg,*.png,*.css,*.ico,/druid/*");
        bean.setInitParameters(initParams);
        return bean;
    }

    /**
     * 控制台开启时才需要去掉 Druid 页面里的广告脚本。
     *
     * @param properties Druid 监控属性
     * @return {@link FilterRegistrationBean}
     */
    @ConditionalOnProperty(prefix = "mcdull.datasource.druid-console", name = "enabled", havingValue = "true")
    @Bean
    public FilterRegistrationBean removeDruidAdFilterRegistrationBean(DruidStatProperties properties) {
        /**
         * 获取监控页面参数
         */
        DruidStatProperties.StatViewServlet druidConfig = properties.getStatViewServlet();
        /**
         * 获取common.js位置
         */
        String pattern = druidConfig.getUrlPattern() != null ? druidConfig.getUrlPattern() : "/druid/*";
        String commonJsPattern = pattern.replaceAll("\\*", "js/common.js");
        final String filePath = "support/http/resources/js/common.js";
        /**
         * 利用Filter进行过滤
         */
        Filter filter = new Filter() {
            @Override
            public void init(FilterConfig filterConfig) throws ServletException {
            }

            @Override
            public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
                chain.doFilter(request, response);
                response.resetBuffer();
                /**
                 * 获取common文件内容
                 */
                String text = Utils.readFromResource(filePath);
                /**
                 * 利用正则表达式删除<footer class="footer">中的<a>标签
                 */
                text = text.replaceAll("<a.*?banner\"></a><br/>", "");
                text = text.replaceAll("powered.*?shrek.wang</a>", "");
                response.getWriter().write(text);
            }

            @Override
            public void destroy() {
            }
        };
        FilterRegistrationBean registrationBean = new FilterRegistrationBean();
        registrationBean.setFilter(filter);
        registrationBean.addUrlPatterns(commonJsPattern);
        return registrationBean;
    }

}
