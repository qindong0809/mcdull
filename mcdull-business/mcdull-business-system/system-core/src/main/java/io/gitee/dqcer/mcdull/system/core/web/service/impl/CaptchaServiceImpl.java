package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.application.vo.ImageCaptchaVO;
import cloud.tianai.captcha.common.response.ApiResponse;
import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.mysql.basic.GenericLogic;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.system.core.model.vo.CaptchaVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ICaptchaService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CaptchaServiceImpl extends GenericLogic implements ICaptchaService {

    private static final String TOKEN_KEY = "login_captcha_token:{}";
    private static final int EXPIRE_SECOND = 65;

    @Resource
    private ImageCaptchaApplication imageCaptchaApplication;
    @Resource
    private ICache cache;

    @Override
    public CaptchaVO get() {
        ApiResponse<ImageCaptchaVO> response = imageCaptchaApplication.generateCaptcha();
        if (!response.isSuccess() || response.getData() == null) {
            LogHelp.error(log, "generate slider captcha error: {}", response.getMsg());
            throw new BusinessException("生成验证码错误");
        }
        return convert(response.getData());
    }

    @Override
    public String verify(String id, ImageCaptchaTrack track) {
        if (StrUtil.isBlank(id) || track == null) {
            throw new BusinessException("验证码错误或已过期，请重新验证");
        }
        ApiResponse<?> response = imageCaptchaApplication.matching(id, track);
        if (!response.isSuccess()) {
            throw new BusinessException("验证码校验失败，请重新拖动滑块");
        }
        String token = UUID.randomUUID().toString().replace("-", StrUtil.EMPTY);
        cache.set(StrUtil.format(TOKEN_KEY, token), token, EXPIRE_SECOND);
        return token;
    }

    @Override
    public void checkCaptcha(String token) {
        if (StrUtil.isBlank(token)) {
            throw new BusinessException("请先完成安全验证");
        }
        String key = StrUtil.format(TOKEN_KEY, token);
        String cached = cache.get(key);
        if (!StrUtil.equals(token, cached)) {
            throw new BusinessException("安全验证已失效，请重新验证");
        }
        // 一次性使用，校验通过即销毁
        cache.delete(key);
    }

    private CaptchaVO convert(ImageCaptchaVO source) {
        CaptchaVO vo = new CaptchaVO();
        vo.setType(source.getType());
        vo.setId(source.getId());
        vo.setBackgroundImage(source.getBackgroundImage());
        vo.setTemplateImage(source.getTemplateImage());
        vo.setBackgroundImageWidth(source.getBackgroundImageWidth());
        vo.setBackgroundImageHeight(source.getBackgroundImageHeight());
        vo.setTemplateImageWidth(source.getTemplateImageWidth());
        vo.setTemplateImageHeight(source.getTemplateImageHeight());
        vo.setData(source.getData());
        vo.setExpireSeconds(EXPIRE_SECOND);
        return vo;
    }
}
