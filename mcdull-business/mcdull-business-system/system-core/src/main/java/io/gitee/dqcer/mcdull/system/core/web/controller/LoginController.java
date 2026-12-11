package io.gitee.dqcer.mcdull.system.core.web.controller;

import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import cn.dev33.satoken.annotation.SaIgnore;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.text.CharSequenceUtil;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.flow.IProcessFlow;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.framework.web.util.IpUtil;
import io.gitee.dqcer.mcdull.system.core.flow.login.LoginContext;
import io.gitee.dqcer.mcdull.system.core.model.dto.CaptchaVerifyDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.LoginDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.CaptchaVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.LogonVO;
import io.gitee.dqcer.mcdull.system.core.web.manager.ICommonManager;
import io.gitee.dqcer.mcdull.system.core.web.service.ICaptchaService;
import io.gitee.dqcer.mcdull.system.core.web.service.ILoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 登录控制器
 *
 * @author dqcer
 * @since 2022/12/26
 */
@RestController
@Tag(name = "登录认证")
public class LoginController extends BasicController {

    @Resource
    private ILoginService loginService;
    @Resource
    private ICaptchaService captchaService;
    @Resource
    private IProcessFlow processFlow;

    @Operation(summary = "查看是否启用验证码")
    @GetMapping("/login/enabled-captcha")
    @SaIgnore
    public Result<Boolean> enabledCaptcha() {
         String suffix = CharSequenceUtil.format("login:enabled_captcha:ip_addr:{}", IpUtil.getIpAddr(super.getRequest()));
        return Result.success(super.rateLimiter(suffix , 5, 1, () -> loginService.isCaptchaEnabled()));
    }

    @Operation(summary = "生成滑块验证码")
    @GetMapping("/login/getCaptcha")
    @SaIgnore
    public Result<CaptchaVO> getCaptcha() {
        String suffix = CharSequenceUtil.format("login:captcha:ip_addr:{}", IpUtil.getIpAddr(super.getRequest()));
        return Result.success(
                super.rateLimiter(suffix , 5, 1, () -> captchaService.get()));
    }

    @Operation(summary = "校验滑块验证码并签发一次性token")
    @PostMapping("/login/getCaptcha")
    @SaIgnore
    public Result<Dict> verifyCaptcha(@RequestBody @Valid CaptchaVerifyDTO dto) {
        String token = captchaService.verify(dto.getId(), dto.getData());
        return Result.success(Dict.create().set("token", token));
    }

    @Operation(summary = "登录")
    @PostMapping("login")
    public Result<LogonVO> login(@RequestBody @Valid LoginDTO dto) throws Exception {
        String suffix = "login:" + dto.getLoginName();
        return Result.success(
                super.rateLimiter(suffix, 5, 1, () -> {
                    LoginContext context = new LoginContext();
                    context.setId("process_flow_login");
                    context.setLoginDTO(dto);
                    processFlow.run(context);
                    return context.getVo();
                }));

    }

    /**
     * 与login返回一致，待确认是否重复
     */
    @Deprecated
    @GetMapping("/current/user-info")
    @Operation(summary = "登录人信息", description = "角色、权限、个人信息")
    public Result<LogonVO> getCurrentUserInfo(@RequestParam(value = "code", required = false) String code) {
        return Result.success(loginService.getCurrentUserInfo(code));
    }

    @Operation(summary = "注销")
    @GetMapping("/login/logout")
    public Result<Boolean> logout() {
        loginService.logout();
        return Result.success(true);
    }

}
