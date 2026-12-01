package io.gitee.dqcer.mcdull.system.core.web.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.core.model.dto.FeedbackAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.FeedbackQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.FeedbackEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.FeedbackVO;

/**
 * Feedback service
 *
 * @author dqcer
 * @since 2024/7/25 9:21
 */

public interface IFeedbackService extends IRepository<FeedbackEntity> {


    PagedVO<FeedbackVO> query(FeedbackQueryDTO dto);

    void add(FeedbackAddDTO dto);
}
