package io.gitee.dqcer.mcdull.system.core.web.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocViewRecordQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.HelpDocEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.HelpDocDetailVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.HelpDocVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.HelpDocViewRecordVO;

import java.util.List;

/**
 * Help Doc Service
 *
 * @author dqcer
 * @since 2024/7/25 9:23
 */

public interface IHelpDocService extends IRepository<HelpDocEntity> {


    HelpDocDetailVO view(Integer helpDocId);

    List<HelpDocVO> queryAllHelpDocList();

    PagedVO<HelpDocViewRecordVO> queryViewRecord(HelpDocViewRecordQueryDTO dto);

    PagedVO<HelpDocVO> query(HelpDocQueryDTO dto);

    HelpDocDetailVO getDetail(Integer helpDocId);

    void add(HelpDocAddDTO dto);

    void update(HelpDocUpdateDTO dto);

    void delete(Integer helpDocId);

    List<HelpDocVO> queryHelpDocByRelationId(Integer relationId);
}
