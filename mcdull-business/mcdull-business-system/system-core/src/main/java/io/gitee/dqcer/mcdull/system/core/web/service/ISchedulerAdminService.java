package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerHistoryQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerTaskQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.SchedulerExecutionVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.SchedulerTaskVO;

/**
 * 平台端定时任务管理服务。
 *
 * @author dqcer
 */
public interface ISchedulerAdminService {

    PagedVO<SchedulerTaskVO> queryTasks(SchedulerTaskQueryDTO dto);

    PagedVO<SchedulerExecutionVO> queryHistory(SchedulerHistoryQueryDTO dto);

    void trigger(String taskName);

    void pause(String taskName);

    void resume(String taskName);

    int purgeHistory();

    int cleanLost(long timeoutMs);
}
