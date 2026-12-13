package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.oss.ObjectHead;
import io.gitee.dqcer.mcdull.framework.oss.ObjectStoragePort;
import io.gitee.dqcer.mcdull.system.core.config.FileCenterProperties;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipInspectDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.UnzipInspectVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveTokenService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 压缩包临时服务：只流式读取，不写对象存储、不写 sys_file。
 */
@Slf4j
@Service
public class FileArchiveServiceImpl implements IFileArchiveService {

    private static final long MB = 1024L * 1024L;
    private static final int PREVIEW_ENTRY_LIMIT = 500;
    private static final long BOMB_ABSOLUTE_LIMIT = 100L * MB;

    @Resource
    private FileCenterProperties properties;
    @Resource
    private IFileService fileService;
    @Resource
    private ObjectStoragePort objectStoragePort;

    @Override
    public UnzipInspectVO inspect(UnzipInspectDTO dto) {
        if (!properties.getUnzip().isEnabled()) {
            throw new BusinessException("服务端解压未启用");
        }
        FileEntity file = this.getZipFile(dto.getFileKey());
        ObjectHead head = objectStoragePort.headByKey(dto.getFileKey());
        this.checkSourceSize(head.getSize());

        UnzipInspectVO vo = new UnzipInspectVO();
        vo.setFileKey(dto.getFileKey());
        int count = 0;
        long totalUncompressed = 0;

        try (InputStream input = objectStoragePort.downloadStreamByKey(dto.getFileKey());
             ZipInputStream zip = new ZipInputStream(input, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                count++;
                String path = this.normalize(entry.getName());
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
    public void writeEntry(IFileArchiveTokenService.ArchiveContext context, HttpServletResponse response) {
        this.getZipFile(context.getFileKey());
        String target = this.normalize(context.getEntryPath());
        String reason = this.validatePath(target);
        if (reason != null) {
            throw new BusinessException("非法条目路径：" + reason);
        }
        boolean preview = "PREVIEW".equalsIgnoreCase(context.getPurpose());

        try (InputStream input = objectStoragePort.downloadStreamByKey(context.getFileKey());
             ZipInputStream zip = new ZipInputStream(input, StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String path = this.normalize(entry.getName());
                if (entry.isDirectory() || !target.equals(path)) {
                    zip.closeEntry();
                    continue;
                }

                String contentType = URLConnection.guessContentTypeFromName(this.baseName(path));
                if (StrUtil.isBlank(contentType)) {
                    contentType = "application/octet-stream";
                }
                this.setEntryHeaders(response, this.baseName(path), contentType, preview, entry.getSize());

                long max = preview
                        ? properties.getUnzip().getMaxPreviewEntryMb() * MB
                        : properties.getUnzip().getMaxSingleEntryMb() * MB;
                if (preview) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    this.copy(zip, bos, max, path);
                    response.getOutputStream().write(bos.toByteArray());
                } else {
                    this.copy(zip, response.getOutputStream(), max, path);
                }
                response.getOutputStream().flush();
                zip.closeEntry();
                return;
            }
        } catch (IOException e) {
            throw new BusinessException("条目读取失败");
        }
        throw new BusinessException("压缩包内不存在该条目");
    }

    @Override
    public void writeExport(IFileArchiveTokenService.ArchiveContext context, HttpServletResponse response) {
        this.getZipFile(context.getFileKey());
        Set<String> wanted = new HashSet<>();
        for (String path : context.getEntryPaths()) {
            String normalized = this.normalize(path);
            String reason = this.validatePath(normalized);
            if (reason != null) {
                throw new BusinessException("非法条目路径：" + reason);
            }
            wanted.add(normalized);
        }
        if (wanted.isEmpty()) {
            throw new BusinessException("导出条目不能为空");
        }

        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment;filename=" + this.encode("unzip-export.zip"));
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");

        long total = 0;
        long maxSingle = properties.getUnzip().getMaxSingleEntryMb() * MB;
        long maxTotal = properties.getUnzip().getMaxTotalUncompressedMb() * MB;
        int written = 0;
        Set<String> done = new HashSet<>();

        try (InputStream input = objectStoragePort.downloadStreamByKey(context.getFileKey());
             ZipInputStream zip = new ZipInputStream(input, StandardCharsets.UTF_8);
             ZipOutputStream out = new ZipOutputStream(response.getOutputStream())) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String path = this.normalize(entry.getName());
                if (entry.isDirectory() || !wanted.contains(path) || done.contains(path)) {
                    zip.closeEntry();
                    continue;
                }
                ZipEntry outEntry = new ZipEntry(path);
                out.putNextEntry(outEntry);
                long size = this.copy(zip, out, maxSingle, path);
                total += size;
                if (total > maxTotal) {
                    throw new BusinessException("导出内容超过总大小限制");
                }
                out.closeEntry();
                done.add(path);
                written++;
                if (written > properties.getUnzip().getMaxEntries()) {
                    throw new BusinessException("导出条目数超过限制");
                }
                zip.closeEntry();
            }
            out.finish();
        } catch (IOException e) {
            throw new BusinessException("临时打包失败");
        }
    }

    private void setEntryHeaders(HttpServletResponse response, String fileName, String contentType,
                                 boolean preview, long size) {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(contentType);
        String disposition = preview ? "inline" : "attachment";
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                disposition + ";filename=" + this.encode(fileName));
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        if (size > 0) {
            response.setContentLengthLong(size);
        }
    }

    private long copy(InputStream input, OutputStream output, long max, String path) throws IOException {
        byte[] buffer = new byte[8192];
        long written = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            written += read;
            if (written > max) {
                throw new BusinessException("条目超过大小限制: " + path);
            }
            output.write(buffer, 0, read);
        }
        return written;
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

    private void checkSourceSize(long size) {
        if (size > properties.getUnzip().getMaxSourceSizeMb() * MB) {
            throw new BusinessException("压缩包超过大小限制，请下载后查看");
        }
    }

    private String normalize(String path) {
        if (StrUtil.isBlank(path)) {
            return "";
        }
        return path.replace('\\', '/').trim();
    }

    private String baseName(String path) {
        String normalized = this.normalize(path);
        int slash = normalized.lastIndexOf('/');
        return slash >= 0 ? normalized.substring(slash + 1) : normalized;
    }

    private String validatePath(String path) {
        String normalized = this.normalize(path);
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

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
