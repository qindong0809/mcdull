package io.gitee.dqcer.mcdull.system.core.config.captcha;

import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.application.TACBuilder;
import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.generator.impl.transform.Base64ImageTransform;
import cloud.tianai.captcha.resource.impl.provider.ClassPathResourceProvider;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 行为验证码配置：构建 tianai 滑块验证码应用（无 starter 装配）。
 *
 * <p>背景图与模板使用 jar 内置资源；校验数据由 {@link CaptchaCacheStore} 桥接到 Redis，
 * 保证多节点部署下验证码可跨实例校验。</p>
 */
@Configuration
public class TianaiCaptchaConfig {

    /** 与旧字符验证码保持一致的 65 秒有效期 */
    private static final long EXPIRE_MILLIS = 65_000L;

    @Resource
    private CaptchaCacheStore captchaCacheStore;

    @Bean
    public ImageCaptchaApplication imageCaptchaApplication() {
        return TACBuilder.builder()
                .setCacheStore(captchaCacheStore)
                .addDefaultTemplate()
                .addResource(
                        CaptchaTypeConstant.SLIDER,
                        new cloud.tianai.captcha.resource.common.model.dto.Resource(
                                ClassPathResourceProvider.NAME, "META-INF/cut-image/resource/1.jpg"
                        )
                )
                .setTransform(new Base64ImageTransform())
                .expire(CaptchaTypeConstant.SLIDER, EXPIRE_MILLIS)
                .build();
    }
}
