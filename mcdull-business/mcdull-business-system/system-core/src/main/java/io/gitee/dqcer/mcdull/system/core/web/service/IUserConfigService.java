package io.gitee.dqcer.mcdull.system.core.web.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import io.gitee.dqcer.mcdull.system.core.model.dto.UserConfigDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserConfigEntity;

public interface IUserConfigService extends IRepository<UserConfigEntity> {

    /**
     * get
     *
     * @param userId userId
     * @return {@link UserConfigEntity }
     */
    UserConfigEntity get(Integer userId);

    /**
     * 查询用户配置，缺失字段使用默认值补齐
     *
     * @param userId userId
     * @return {@link UserConfigEntity }
     */
    UserConfigEntity getWithDefault(Integer userId);

    /**
     * 保存当前登录人配置，并同步刷新会话
     *
     * @param dto 个人设置
     * @return {@link UserConfigEntity }
     */
    UserConfigEntity save(UserConfigDTO dto);
}
