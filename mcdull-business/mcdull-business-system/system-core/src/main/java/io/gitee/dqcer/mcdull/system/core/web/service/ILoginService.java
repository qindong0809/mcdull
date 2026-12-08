package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.LoginLogResultTypeEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.LogonVO;

import java.util.List;

/**
 * Login service
 *
 * @author dqcer
 * @since 2024/7/25 9:24
 */

public interface ILoginService {

    void saveLoginLog(String loginName, LoginLogResultTypeEnum resultTypeEnum, String remark);

    /**
     * 构建登录信息
     *
     * @param userEntity 用户
     * @param roleId     当前生效角色 id（多角色切换场景由请求头指定）
     */
    LogonVO buildLogonVo(UserEntity userEntity, Integer roleId);

    /**
     * 注销
     */
    void logout();

    /**
     * 获取权限列表
     *
     * @param userId 用户id
     * @return {@link List}<{@link String}>
     */
    List<String> getPermissionList(Integer userId);

    /**
     * 获取角色列表
     *
     * @param userId 用户id
     * @return {@link List}<{@link String}>
     */
    List<String> getRoleList(Integer userId);

    /**
     * 获取当前用户信息
     *
     * @param code 应用编码，来自门户系统卡片
     * @return {@link LogonVO}
     */
    LogonVO getCurrentUserInfo(String code);

    /**
     * 清除指定用户之前登录产生的菜单缓存（含所有 app/tenant 组合）。
     * 重新登录成功时调用，避免命中旧菜单和旧 token。
     *
     * @param userId 用户id
     */
    void clearUserMenuCache(Integer userId);

    /**
     * 是否启用验证码
     *
     * @return {@link Boolean}
     */
    Boolean isCaptchaEnabled();

}
