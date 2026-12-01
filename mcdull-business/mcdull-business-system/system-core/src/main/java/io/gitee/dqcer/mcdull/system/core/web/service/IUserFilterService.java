package io.gitee.dqcer.mcdull.system.core.web.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import io.gitee.dqcer.mcdull.system.core.model.dto.UserFilterDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserFilterEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.UserFilterVO;

import java.util.List;

/**
 * user filter
 *
 * @author qin.dong
 * @since  2026/02/09
 */
public interface IUserFilterService extends IRepository<UserFilterEntity> {

    List<UserFilterVO> getList(Integer userId, Integer roleId,String categoryCode, String subCategoryCode);

    boolean delete(Integer id);

    boolean save(Integer userId, Integer roleId, UserFilterDTO dto);
}
