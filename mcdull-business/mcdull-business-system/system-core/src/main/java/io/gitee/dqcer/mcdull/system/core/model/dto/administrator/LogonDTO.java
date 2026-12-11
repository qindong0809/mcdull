package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import org.hibernate.validator.constraints.Length;

@Data
public class LogonDTO implements DTO {

    @NotBlank
    @Length(min = 1, max = 32)
    private String username;

    @NotBlank
    private String password;

    /** 行为验证码一次性校验token（滑块校验通过后签发） */
    @NotBlank
    private String uuid;

    private String ip;
}
