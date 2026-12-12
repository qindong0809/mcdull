package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.oss.ObjectStoragePort;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.FileMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileBizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文件删除时必须同时清理对象存储，否则会留下孤儿对象。
 */
class FileServiceImplDeleteTest {

    private static final String TABLE_NAME = "sys_file";

    private FileServiceImpl fileService;
    private ObjectStoragePort objectStoragePort;
    private IFileBizService fileBizService;
    private FileMapper fileMapper;

    @BeforeEach
    void setUp() {
        fileService = new FileServiceImpl();
        objectStoragePort = mock(ObjectStoragePort.class);
        fileBizService = mock(IFileBizService.class);
        fileMapper = mock(FileMapper.class);

        ReflectionTestUtils.setField(fileService, "objectStoragePort", objectStoragePort);
        ReflectionTestUtils.setField(fileService, "fileBizService", fileBizService);
        ReflectionTestUtils.setField(fileService, "baseMapper", fileMapper);
    }

    @Test
    @DisplayName("1. 单文件删除会删除对象存储文件")
    void removeSingleFileDeletesObject() {
        when(fileBizService.get(TABLE_NAME)).thenReturn(Map.of(10, List.of(1)));
        when(fileMapper.selectById(1)).thenReturn(this.file(1, "public/2026-12/a.zip"));

        fileService.remove(1, 10, FileEntity.class);

        verify(objectStoragePort).deleteByKey("public/2026-12/a.zip");
        verify(fileBizService).deleteByBizCode(1, 10, TABLE_NAME);
    }

    @Test
    @DisplayName("2. 批量删除会调用批量对象删除端口")
    void removeFilesByBizDeletesObjects() {
        when(fileBizService.get(TABLE_NAME)).thenReturn(Map.of(10, List.of(1, 2)));
        when(fileMapper.selectByIds(List.of(1, 2))).thenReturn(List.of(
                this.file(1, "public/2026-12/a.zip"),
                this.file(2, "public/2026-12/b.zip")));

        fileService.remove(10, FileEntity.class);

        verify(objectStoragePort).deleteByKeys(List.of("public/2026-12/a.zip", "public/2026-12/b.zip"));
        verify(fileBizService).deleteByBizCode(10, TABLE_NAME);
    }

    private FileEntity file(Integer id, String fileKey) {
        FileEntity entity = new FileEntity();
        entity.setId(id);
        entity.setFileKey(fileKey);
        return entity;
    }
}
