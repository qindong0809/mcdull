package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.entity.FileTaskEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskEntryVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskVO;

import java.util.List;

/**
 * 统一文件任务服务。
 */
public interface IFileTaskService {

    /**
     * 创建任务；相同 requestId 返回已有任务，保证幂等。
     */
    FileTaskEntity create(FileTaskEntity entity);

    /**
     * 按任务号查询。
     */
    FileTaskEntity getByTaskNo(String taskNo);

    /**
     * 转为 VO，并解析结果文件。
     */
    FileTaskVO toVO(FileTaskEntity entity);

    /**
     * 更新任务进度。
     */
    void updateProgress(Integer taskId, String stage, Integer progress,
                        Integer processed, Integer success, Integer failed);

    /**
     * 标记任务完成。
     */
    void finish(Integer taskId, int status, String errorMessage, String resultJson);

    /**
     * 标记任务开始执行。
     */
    void markRunning(Integer taskId);

    /**
     * 判断任务是否已被取消。
     */
    boolean isCancelled(Integer taskId);

    /**
     * 取消任务。
     */
    void cancel(String taskNo);

    /**
     * 提交异步任务，受并发限制保护。
     */
    void submit(Integer taskId, Runnable work);

    /**
     * 保存任务条目。
     */
    void saveEntry(FileTaskEntryVO entryVO, Integer taskId);

    /**
     * 查询任务条目。
     */
    List<FileTaskEntryVO> listEntries(Integer taskId);
}
