package io.gitee.dqcer.mcdull.system.core.web.service;

import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import io.gitee.dqcer.mcdull.system.core.model.vo.CaptchaVO;

/**
 * 行为验证码服务契约。
 *
 * @author dqcer
 * @since 2024/7/25 9:16
 */
public interface ICaptchaService {

    /**
     * 生成滑块验证码
     */
    CaptchaVO get();

    /**
     * 校验滑块轨迹，成功签发一次性 token（供登录接口使用）
     *
     * @param id    验证码 id
     * @param track 前端操作轨迹
     * @return 一次性校验 token
     */
    String verify(String id, ImageCaptchaTrack track);

    /**
     * 登录时校验一次性 token，校验通过即销毁
     *
     * @param token 校验 token
     */
    void checkCaptcha(String token);
}
