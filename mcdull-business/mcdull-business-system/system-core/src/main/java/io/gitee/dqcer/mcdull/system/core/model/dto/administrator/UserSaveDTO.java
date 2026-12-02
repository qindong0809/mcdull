package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class UserSaveDTO implements DTO {

    @NotBlank
    private String username;

    @NotBlank
    private String nickname;

    /**
     * 新增必填；编辑留空表示不修改密码
     */
    private String password;

    private String email;

    private String description;

    /**
     * 1 正常，2 停用
     */
    private Integer status;

    /**
     * 直接分配的用户菜单
     */
    private List<Integer> menuIds;
}
