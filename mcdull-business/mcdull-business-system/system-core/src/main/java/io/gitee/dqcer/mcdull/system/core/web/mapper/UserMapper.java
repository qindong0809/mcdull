package io.gitee.dqcer.mcdull.system.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * User mapper
 *
 * @author dqcer
 * @since 2022/12/26
 */
public interface UserMapper extends BaseMapper<UserEntity> {

    @Select("SELECT id FROM sys_user WHERE login_name_key = #{loginNameKey} LIMIT 1")
    Integer selectIdByLoginNameKey(@Param("loginNameKey") String loginNameKey);

}
