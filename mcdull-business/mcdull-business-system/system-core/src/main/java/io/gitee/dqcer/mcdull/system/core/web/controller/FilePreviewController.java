package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.oss.ObjectHead;
import io.gitee.dqcer.mcdull.framework.oss.ObjectStoragePort;
import io.gitee.dqcer.mcdull.system.core.model.dto.PreviewTokenCreateDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewCapabilityVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewTokenVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileCapabilityService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFilePreviewTokenService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 文件预览能力、令牌与流式预览接口。
 */
@RestController
@Tag(name = "文件预览与解压")
@RequestMapping({"", GlobalConstant.ADMINISTRATOR_PATH})
public class FilePreviewController {

    @Resource
    private IFileCapabilityService fileCapabilityService;
    @Resource
    private IFilePreviewTokenService filePreviewTokenService;
    @Resource
    private IFileService fileService;
    @Resource
    private ObjectStoragePort objectStoragePort;

    @Operation(summary = "预览能力清单")
    @GetMapping("/file/preview/capabilities")
    @SaCheckEL("stp.hasPermission('platform:support:file:preview') or stpAdmin.hasPermission('platform:support:file:preview')")
    public Result<PreviewCapabilityVO> capabilities() {
        return Result.success(fileCapabilityService.getCapabilities());
    }

    @Operation(summary = "申请预览令牌")
    @PostMapping("/file/preview/token")
    @SaCheckEL("stp.hasPermission('platform:support:file:preview') or stpAdmin.hasPermission('platform:support:file:preview')")
    public Result<PreviewTokenVO> createToken(@RequestBody @Valid PreviewTokenCreateDTO dto) {
        return Result.success(filePreviewTokenService.create(dto));
    }

    @Operation(summary = "内联流式预览")
    @GetMapping("/file/preview/inline")
    public void inline(@RequestParam String token,
                       @RequestHeader(value = HttpHeaders.RANGE, required = false) String range,
                       HttpServletResponse response) {
        IFilePreviewTokenService.PreviewContext context = filePreviewTokenService.verify(token);
        FileEntity file = fileService.getByFileKey(context.getFileKey());
        if (file == null) {
            throw new BusinessException("预览文件不存在");
        }
        ObjectHead head = objectStoragePort.headByKey(context.getFileKey());
        long size = head.getSize();
        long[] rangeInfo = this.parseRange(range, size);
        long start = rangeInfo[0];
        long length = rangeInfo[2];
        boolean partial = rangeInfo[3] == 1;

        String contentType = StrUtil.blankToDefault(head.getContentType(),
                MediaTypeFactory.getMediaType(file.getFileName())
                        .map(MediaType::toString)
                        .orElse("application/octet-stream"));
        String encodedName = URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(contentType);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "inline;filename=" + encodedName);
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS,
                HttpHeaders.CONTENT_DISPOSITION + ", " + HttpHeaders.CONTENT_RANGE);
        response.setContentLengthLong(length);
        if (partial) {
            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
            response.setHeader(HttpHeaders.CONTENT_RANGE,
                    "bytes " + start + "-" + (start + length - 1) + "/" + size);
        } else {
            response.setStatus(HttpServletResponse.SC_OK);
        }

        try (InputStream input = objectStoragePort.downloadStreamByKey(context.getFileKey())) {
            long skipped = 0;
            while (skipped < start) {
                long count = input.skip(start - skipped);
                if (count <= 0) {
                    if (input.read() == -1) {
                        break;
                    }
                    count = 1;
                }
                skipped += count;
            }
            OutputStream output = response.getOutputStream();
            byte[] buffer = new byte[8192];
            long remaining = length;
            while (remaining > 0) {
                int read = input.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                if (read == -1) {
                    break;
                }
                output.write(buffer, 0, read);
                remaining -= read;
            }
            output.flush();
        } catch (IOException e) {
            throw new BusinessException("预览文件读取失败");
        }
    }

    private long[] parseRange(String range, long size) {
        long start = 0;
        long end = size - 1;
        if (StrUtil.isNotBlank(range) && range.startsWith("bytes=")) {
            String spec = range.substring(6).trim();
            int dash = spec.indexOf('-');
            try {
                if (dash > 0) {
                    start = Long.parseLong(spec.substring(0, dash));
                    if (dash < spec.length() - 1) {
                        end = Long.parseLong(spec.substring(dash + 1));
                    }
                } else if (dash == 0 && spec.length() > 1) {
                    long suffix = Long.parseLong(spec.substring(1));
                    start = Math.max(0, size - suffix);
                }
            } catch (NumberFormatException e) {
                throw new BusinessException("Range 参数错误");
            }
        }
        if (size <= 0) {
            return new long[]{0, -1, 0, 0};
        }
        if (start < 0 || start >= size || end < start) {
            throw new BusinessException("Range 参数错误");
        }
        end = Math.min(end, size - 1);
        long length = end - start + 1;
        long partial = (start > 0 || end < size - 1) ? 1 : 0;
        return new long[]{start, end, length, partial};
    }
}
