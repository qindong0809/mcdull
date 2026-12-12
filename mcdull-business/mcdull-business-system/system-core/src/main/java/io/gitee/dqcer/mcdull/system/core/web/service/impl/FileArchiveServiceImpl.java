package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.common.CustomMultipartFile;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.oss.ObjectHead;
import io.gitee.dqcer.mcdull.framework.oss.ObjectStoragePort;
import io.gitee.dqcer.mcdull.system.core.config.FileCenterProperties;
import io.gitee.dqcer.mcdull.system.core.config.constants.FileTaskConst;
import io.gitee.dqcer.mcdull.system.core.model.dto.FileTaskCreateDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipInspectDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileTaskEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.FileFolderTypeEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskEntryVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileUploadVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UnzipInspectVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileTaskService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 压缩包预检与服务端解压实现。
 */
@Slf4j
@Service
public class FileArchiveServiceImpl implements IFileArchiveService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final long MB = 1024L * 1024L;
    private static final int PREVIEW_ENTRY_LIMIT = 500;
    private static final long BOMB_ABSOLUTE_LIMIT = 100L * 1024L * 1024L;

    @Resource
    private FileCenterProperties properties;
    @Resource
    private IFileService fileService;
    @Resource
    private IFileTaskService fileTaskService;
    @Resource
    private ObjectStoragePort objectStoragePort;

    @Override
    public UnzipInspectVO inspect(UnzipInspectDTO dto) {
        if (!properties.getUnzip().isEnabled()) {
            throw new BusinessException("服务端解压未启用");
        }
        FileEntity file = this.getZipFile(dto.getFileKey());
        ObjectHead head = objectStoragePort.headByKey(dto.getFileKey());
        if (head.getSize() > properties.getUnzip().getMaxSourceSizeMb() * MB) {
            throw new BusinessException("压缩包超过大小限制，请下载后查看");
        }

        UnzipInspectVO vo = new UnzipInspectVO();
        vo.setFileKey(dto.getFileKey());
        int count = 0;
        long totalUncompressed = 0;

        try (InputStream input = objectStoragePort.downloadStreamByKey(dto.getFileKey());
             ZipInputStream zip = new ZipInputStream(input, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                count++;
                String path = this.normalizePath(entry.getName());
                long size = entry.isDirectory() ? 0 : Math.max(0, entry.getSize());
                totalUncompressed += size;

                if (count <= PREVIEW_ENTRY_LIMIT) {
                    UnzipInspectVO.Entry item = new UnzipInspectVO.Entry();
                    item.setPath(path);
                    item.setName(this.baseName(path));
                    item.setDirectory(entry.isDirectory());
                    item.setSize(size);
                    String reason = this.validatePath(path);
                    item.setRisk(reason != null);
                    item.setReason(reason);
                    vo.getEntries().add(item);
                }
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new BusinessException("压缩包读取失败");
        }

        vo.setTotalEntries(count);
        vo.setTotalSize(totalUncompressed);
        if (count > properties.getUnzip().getMaxEntries()) {
            vo.setValid(false);
            vo.setMessage("条目数超过限制");
        } else if (totalUncompressed > properties.getUnzip().getMaxTotalUncompressedMb() * MB) {
            vo.setValid(false);
            vo.setMessage("解压后总大小超过限制");
        } else if (head.getSize() > 0
                && totalUncompressed > BOMB_ABSOLUTE_LIMIT
                && totalUncompressed / head.getSize() > properties.getUnzip().getCompressionRatioThreshold()) {
            vo.setValid(false);
            vo.setMessage("检测到疑似压缩炸弹");
        }
        return vo;
    }

    @Override
    public FileTaskVO createUnzipTask(FileTaskCreateDTO dto) {
        if (!properties.getUnzip().isEnabled()) {
            throw new BusinessException("服务端解压未启用");
        }
        UnzipInspectDTO inspectDTO = new UnzipInspectDTO();
        inspectDTO.setFileKey(dto.getSourceFileKey());
        UnzipInspectVO inspectVO = this.inspect(inspectDTO);
        if (!inspectVO.isValid()) {
            throw new BusinessException("压缩包预检失败：" + inspectVO.getMessage());
        }

        FileEntity file = this.getZipFile(dto.getSourceFileKey());
        FileTaskEntity entity = new FileTaskEntity();
        entity.setTaskType(FileTaskConst.Type.UNZIP);
        entity.setSourceFileKey(dto.getSourceFileKey());
        entity.setSourceFileName(file.getFileName());
        entity.setSourceSize((long) file.getFileSize());
        entity.setRequestId(dto.getRequestId());
        entity.setOptionsJson(this.optionsJson(dto));
        entity.setTotalEntries(dto.getEntryPaths() == null || dto.getEntryPaths().isEmpty()
                ? inspectVO.getTotalEntries()
                : dto.getEntryPaths().size());

        FileTaskEntity task = fileTaskService.create(entity);
        Integer folderType = dto.getTargetFolderType() == null
                ? FileFolderTypeEnum.UNZIP.getValue()
                : dto.getTargetFolderType();
        int total = entity.getTotalEntries();
        fileTaskService.submit(task.getId(), () -> this.executeUnzip(task.getId(), dto, folderType, total));
        return fileTaskService.toVO(task);
    }

    private void executeUnzip(Integer taskId, FileTaskCreateDTO dto, Integer folderType, int total) {
        fileTaskService.markRunning(taskId);
        int processed = 0;
        int success = 0;
        int failed = 0;
        List<FileVO> results = new ArrayList<>();
        Set<String> wanted = dto.getEntryPaths() == null || dto.getEntryPaths().isEmpty()
                ? null
                : new HashSet<>(dto.getEntryPaths());

        try (InputStream input = objectStoragePort.downloadStreamByKey(dto.getSourceFileKey());
             ZipInputStream zip = new ZipInputStream(input, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (fileTaskService.isCancelled(taskId)) {
                    fileTaskService.finish(taskId, FileTaskConst.Status.CANCELLED, "用户取消", null);
                    return;
                }
                String path = this.normalizePath(entry.getName());
                if (entry.isDirectory() || (wanted != null && !wanted.contains(path))) {
                    zip.closeEntry();
                    continue;
                }

                FileTaskEntryVO entryVO = new FileTaskEntryVO();
                entryVO.setSourcePath(path);
                entryVO.setEntrySize(entry.getSize() > 0 ? entry.getSize() : 0L);
                String reason = this.validatePath(path);
                if (reason != null) {
                    failed++;
                    entryVO.setStatus(FileTaskConst.Status.FAILED);
                    entryVO.setErrorMessage(reason);
                    fileTaskService.saveEntry(entryVO, taskId);
                    processed++;
                    zip.closeEntry();
                    continue;
                }

                try {
                    byte[] bytes = this.readEntry(zip, path);
                    String displayName = Boolean.TRUE.equals(dto.getFlatten()) ? this.baseName(path) : path;
                    String contentType = URLConnection.guessContentTypeFromName(displayName);
                    if (StrUtil.isBlank(contentType)) {
                        contentType = "application/octet-stream";
                    }
                    CustomMultipartFile multipartFile = new CustomMultipartFile(
                            displayName, displayName, contentType, bytes);
                    FileUploadVO uploaded = fileService.fileUpload(multipartFile, folderType);
                    FileVO fileVO = new FileVO();
                    fileVO.setFileId(uploaded.getFileId());
                    fileVO.setFileName(uploaded.getFileName());
                    fileVO.setFileSize(uploaded.getFileSize());
                    fileVO.setFileType(uploaded.getFileType());
                    fileVO.setFileKey(uploaded.getFileKey());
                    fileVO.setFileUrl(uploaded.getFileUrl());
                    results.add(fileVO);

                    entryVO.setStatus(FileTaskConst.Status.SUCCESS);
                    entryVO.setTargetFileKey(uploaded.getFileKey());
                    success++;
                } catch (Exception e) {
                    failed++;
                    entryVO.setStatus(FileTaskConst.Status.FAILED);
                    entryVO.setErrorMessage(e.getMessage());
                    log.warn("Unzip entry failed: {}", path, e);
                }
                fileTaskService.saveEntry(entryVO, taskId);
                processed++;
                int progress = total > 0 ? (int) (processed * 100L / total) : 0;
                fileTaskService.updateProgress(taskId, FileTaskConst.Stage.EXTRACTING,
                        progress, processed, success, failed);
                zip.closeEntry();
            }
            String resultJson = MAPPER.writeValueAsString(results);
            int status = failed > 0 ? FileTaskConst.Status.PARTIAL : FileTaskConst.Status.SUCCESS;
            fileTaskService.finish(taskId, status, null, resultJson);
        } catch (Throwable e) {
            log.error("Unzip task failed, taskId={}", taskId, e);
            fileTaskService.finish(taskId, FileTaskConst.Status.FAILED, e.getMessage(), null);
        }
    }

    private byte[] readEntry(ZipInputStream zip, String path) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long written = 0;
        int read;
        long max = properties.getUnzip().getMaxSingleEntryMb() * MB;
        while ((read = zip.read(buffer)) != -1) {
            written += read;
            if (written > max) {
                throw new BusinessException("条目超过单文件大小限制: " + path);
            }
            bos.write(buffer, 0, read);
        }
        return bos.toByteArray();
    }

    private FileEntity getZipFile(String fileKey) {
        FileEntity file = fileService.getByFileKey(fileKey);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }
        if (!"zip".equalsIgnoreCase(StrUtil.blankToDefault(file.getFileType(), ""))) {
            throw new BusinessException("仅支持 ZIP 压缩包");
        }
        return file;
    }

    private String optionsJson(FileTaskCreateDTO dto) {
        try {
            return MAPPER.writeValueAsString(dto);
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizePath(String path) {
        if (StrUtil.isBlank(path)) {
            return "";
        }
        return path.replace('\\', '/').trim();
    }

    private String baseName(String path) {
        String normalized = this.normalizePath(path);
        int slash = normalized.lastIndexOf('/');
        return slash >= 0 ? normalized.substring(slash + 1) : normalized;
    }

    private String validatePath(String path) {
        String normalized = this.normalizePath(path);
        if (normalized.isEmpty()) {
            return "路径为空";
        }
        if (normalized.startsWith("/") || normalized.matches("^[A-Za-z]:.*")) {
            return "非法绝对路径";
        }
        int depth = 0;
        for (String segment : normalized.split("/")) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                return "非法路径穿越";
            }
            depth++;
        }
        if (depth > properties.getUnzip().getMaxDepth()) {
            return "目录层级过深";
        }
        return null;
    }
}
