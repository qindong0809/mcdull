package io.gitee.dqcer.mcdull.framework.tag.config;

import io.gitee.dqcer.mcdull.framework.tag.EnvTagContext;
import io.gitee.dqcer.mcdull.framework.tag.context.EnvTagContextHolder;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * 环境标签只读契约的自动配置。
 *
 * <p>只负责提供 {@link EnvTagContext} 读取能力，不受 {@code mcdull.tag.enabled} 控制。
 * 标签路由、透传与清洗能力关闭时，契约仍然存在，{@link EnvTagContext#getTag()} 返回 null。</p>
 *
 * @author dqcer
 */
@AutoConfiguration
@AutoConfigureBefore(TagAutoConfiguration.class)
@ConditionalOnClass(EnvTagContext.class)
public class TagContextAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public EnvTagContext envTagContext() {
        return EnvTagContextHolder::getTag;
    }
}
