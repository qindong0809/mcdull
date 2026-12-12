package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.config.FileCenterProperties;
import io.gitee.dqcer.mcdull.system.core.config.constants.FileTaskConst;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileTaskEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileTaskEntryEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskEntryVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.FileTaskEntryMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.FileTaskMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileTaskService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 统一文件任务服务实现。
 */
@Slf4j
@Service
public class FileTaskServiceImpl implements IFileTaskService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Resource
    private FileTaskMapper fileTaskMapper;
    @Resource
    private FileTaskEntryMapper fileTaskEntryMapper;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private FileCenterProperties properties;

    private final AtomicInteger runningTasks = new AtomicInteger();

    @Override
    public FileTaskEntity create(FileTaskEntity entity) {
        FileTaskEntity exist = fileTaskMapper.selectOne(new LambdaQueryWrapper<FileTaskEntity>()
                .eq(FileTaskEntity::getRequestId, entity.getRequestId())
                .last("limit 1"));
        if (exist != null) {
            return exist;
        }
        entity.setTaskNo("UNZIP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        entity.setStatus(FileTaskConst.Status.QUEUED);
        entity.setStage(FileTaskConst.Stage.QUEUED);
        entity.setProgress(0);
        if (entity.getTotalEntries() == null) {
            entity.setTotalEntries(0);
        }
        entity.setProcessedEntries(0);
        entity.setSuccessEntries(0);
        entity.setFailedEntries(0);
        entity.setOperatorId(UserContextHolder.userId());
        entity.setTenantId(UserContextHolder.current().getTenantId());
        entity.setExpireTime(new Date(System.currentTimeMillis()
                + properties.getUnzip().getTaskTtlHours() * 3600L * 1000L));
        fileTaskMapper.insert(entity);
        return entity;
    }

    @Override
    public FileTaskEntity getByTaskNo(String taskNo) {
        return fileTaskMapper.selectOne(new LambdaQueryWrapper<FileTaskEntity>()
                .eq(FileTaskEntity::getTaskNo, taskNo)
                .last("limit 1"));
    }

    @Override
    public FileTaskVO toVO(FileTaskEntity entity) {
        FileTaskVO vo = new FileTaskVO();
        vo.setId(entity.getId());
        vo.setTaskNo(entity.getTaskNo());
        vo.setTaskType(entity.getTaskType());
        vo.setSourceFileKey(entity.getSourceFileKey());
        vo.setSourceFileName(entity.getSourceFileName());
        vo.setStatus(entity.getStatus());
        vo.setStage(entity.getStage());
        vo.setProgress(entity.getProgress());
        vo.setTotalEntries(entity.getTotalEntries());
        vo.setProcessedEntries(entity.getProcessedEntries());
        vo.setSuccessEntries(entity.getSuccessEntries());
        vo.setFailedEntries(entity.getFailedEntries());
        vo.setErrorMessage(entity.getErrorMessage());
        vo.setStartedTime(entity.getStartedTime());
        vo.setFinishedTime(entity.getFinishedTime());
        vo.setResultFiles(this.parseResultFiles(entity.getResultJson()));
        return vo;
    }

    @Override
    public void markRunning(Integer taskId) {
        FileTaskEntity entity = new FileTaskEntity();
        entity.setId(taskId);
        entity.setStatus(FileTaskConst.Status.RUNNING);
        entity.setStage(FileTaskConst.Stage.PRECHECK);
        entity.setStartedTime(new Date());
        fileTaskMapper.updateById(entity);
    }

    @Override
    public void updateProgress(Integer taskId, String stage, Integer progress,
                               Integer processed, Integer success, Integer failed) {
        FileTaskEntity entity = new FileTaskEntity();
        entity.setId(taskId);
        entity.setStage(stage);
        entity.setProgress(progress);
        entity.setProcessedEntries(processed);
        entity.setSuccessEntries(success);
        entity.setFailedEntries(failed);
        fileTaskMapper.updateById(entity);
    }

    @Override
    public void finish(Integer taskId, int status, String errorMessage, String resultJson) {
        FileTaskEntity entity = new FileTaskEntity();
        entity.setId(taskId);
        entity.setStatus(status);
        entity.setStage(FileTaskConst.Stage.FINISHING);
        entity.setProgress(100);
        entity.setErrorMessage(errorMessage);
        entity.setResultJson(resultJson);
        entity.setFinishedTime(new Date());
        fileTaskMapper.updateById(entity);
    }

    @Override
    public boolean isCancelled(Integer taskId) {
        FileTaskEntity entity = fileTaskMapper.selectById(taskId);
        return entity != null && FileTaskConst.Status.CANCELLED == entity.getStatus();
    }

    @Override
    public void cancel(String taskNo) {
        FileTaskEntity current = this.getByTaskNo(taskNo);
        if (current == null) {
            throw new BusinessException("任务不存在");
        }
        if (current.getStatus() != null && current.getStatus() >= FileTaskConst.Status.SUCCESS) {
            return;
        }
        FileTaskEntity entity = new FileTaskEntity();
        entity.setId(current.getId());
        entity.setStatus(FileTaskConst.Status.CANCELLED);
        entity.setErrorMessage("用户取消");
        entity.setFinishedTime(new Date());
        fileTaskMapper.updateById(entity);
    }

    @Override
    public void submit(Integer taskId, Runnable work) {
        int max = properties.getUnzip().getMaxConcurrentTasks();
        if (runningTasks.get() >= max) {
            throw new BusinessException("文件任务过多，请稍后重试");
        }
        runningTasks.incrementAndGet();
        threadPoolTaskExecutor.submit(() -> {
            try {
                work.run();
            } catch (Throwable e) {
                log.error("File task execution failed, taskId={}", taskId, e);
                this.finish(taskId, FileTaskConst.Status.FAILED, e.getMessage(), null);
            } finally {
                runningTasks.decrementAndGet();
            }
        });
    }

    @Override
    public void saveEntry(FileTaskEntryVO entryVO, Integer taskId) {
        FileTaskEntryEntity entity = new FileTaskEntryEntity();
        entity.setTaskId(taskId);
        entity.setSourcePath(entryVO.getSourcePath());
        entity.setEntrySize(entryVO.getEntrySize());
        entity.setStatus(entryVO.getStatus());
        entity.setTargetFileKey(entryVO.getTargetFileKey());
        entity.setErrorMessage(entryVO.getErrorMessage());
        fileTaskEntryMapper.insert(entity);
    }

    @Override
    public List<FileTaskEntryVO> listEntries(Integer taskId) {
        return fileTaskEntryMapper.selectList(new LambdaQueryWrapper<FileTaskEntryEntity>()
                        .eq(FileTaskEntryEntity::getTaskId, taskId)
                        .orderByAsc(FileTaskEntryEntity::getId))
                .stream()
                .map(entity -> {
                    FileTaskEntryVO vo = new FileTaskEntryVO();
                    vo.setSourcePath(entity.getSourcePath());
                    vo.setStatus(entity.getStatus());
                    vo.setTargetFileKey(entity.getTargetFileKey());
                    vo.setErrorMessage(entity.getErrorMessage());
                    return vo;
                })
                .collect(Collectors.toList());
    }

    private List<FileVO> parseResultFiles(String resultJson) {
        if (resultJson == null || resultJson.isEmpty()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(resultJson, new TypeReference<List<FileVO>>() {
            });
        } catch (JsonProcessingException e) {
            log.warn("Parse file task result failed: {}", resultJson, e);
            return List.of();
        }
    }
}
