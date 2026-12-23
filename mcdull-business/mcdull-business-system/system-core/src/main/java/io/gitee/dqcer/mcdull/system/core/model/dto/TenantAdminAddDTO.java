package io.gitee.dqcer.mcdull.system.core.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 平台侧为租户新增管理员（直连目标租户库写 sys_user，administrator_flag=1）。
 *
 * @author dqcer
 */
@Data
public class TenantAdminAddDTO {

    @NotNull(message = "租户不能为空")
    private Integer tenantId;

    @NotBlank(message = "登录账号不能为空")
    private String loginName;

    @NotBlank(message = "用户名称不能为空")
    private String actualName;

    /** 前端 AES 密文，与登录/改密协议一致 */
    @NotBlank(message = "密码不能为空")
    private String password;

    private String email;

    private String phone;
}
