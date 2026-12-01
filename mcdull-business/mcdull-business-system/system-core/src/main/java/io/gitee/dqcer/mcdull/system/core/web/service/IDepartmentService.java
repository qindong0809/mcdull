package io.gitee.dqcer.mcdull.system.core.web.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import io.gitee.dqcer.mcdull.system.core.model.dto.DeptInsertDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.DeptUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.DepartmentEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.DepartmentInfoVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.DepartmentTreeInfoVO;

import java.util.List;
import java.util.Map;

/**
 * Department Service
 *
 * @author dqcer
 * @since 2024/7/25 9:20
 */

public interface IDepartmentService extends IRepository<DepartmentEntity> {

    List<DepartmentInfoVO> getAll();

    boolean insert(DeptInsertDTO dto);

    boolean update(Integer id, DeptUpdateDTO dto);

    boolean delete(Integer id);

    List<DepartmentTreeInfoVO> departmentTree();

    Map<Integer, String> getNameMap(List<Integer> idList);

    List<Integer> getChildrenIdList(Integer departmentId);

    DepartmentEntity getById(Integer departmentId);

    List<DepartmentEntity> getTreeList(Integer parentDeptId);
}
