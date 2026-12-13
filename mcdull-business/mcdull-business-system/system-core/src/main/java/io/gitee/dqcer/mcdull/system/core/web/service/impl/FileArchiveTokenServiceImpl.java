package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.system.core.config.FileCenterProperties;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipEntryTokenDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipExportDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.ArchiveTokenVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewCapabilityVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveTokenService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileCapabilityService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 压缩包临时访问令牌实现，令牌自包含且通过 HMAC 签名。
 */
@Service
public class FileArchiveTokenServiceImpl implements IFileArchiveTokenService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    @Resource
    private FileCenterProperties properties;
    @Resource
    private IFileService fileService;
    @Resource
    private IFileCapabilityService fileCapabilityService;

    @Override
    public ArchiveTokenVO createEntryToken(UnzipEntryTokenDTO dto) {
        FileEntity file = this.requireFile(dto.getFileKey());
        String entryPath = this.normalize(dto.getEntryPath());
        String reason = this.validatePath(entryPath);
        if (reason != null) {
            throw new BusinessException("非法条目路径：" + reason);
        }
        String purpose = StrUtil.blankToDefault(dto.getPurpose(), "PREVIEW").toUpperCase();
        if (!"PREVIEW".equals(purpose) && !"DOWNLOAD".equals(purpose)) {
            throw new BusinessException("令牌用途不支持");
        }

        Map<String, Object> payload = this.basePayload(file.getFileKey());
        payload.put("type", "ENTRY");
        payload.put("entryPath", entryPath);
        payload.put("purpose", purpose);
        String token = this.sign(payload);

        ArchiveTokenVO vo = new ArchiveTokenVO();
        vo.setToken(token);
        vo.setUrl("/api/system/file/unzip/entry/content?token=" + this.encode(token));
        vo.setExpiresIn(properties.getUnzip().getTokenTtlSeconds());
        PreviewCapabilityVO.FileCapability capability = fileCapabilityService.getCapability(entryPath);
        vo.setViewer(capability == null || capability.getViewer() == null ? "download" : capability.getViewer());
        vo.setFileName(this.baseName(entryPath));
        return vo;
    }

    @Override
    public ArchiveTokenVO createExportToken(UnzipExportDTO dto) {
        FileEntity file = this.requireFile(dto.getFileKey());
        List<String> entryPaths = dto.getEntryPaths().stream()
                .map(this::normalize)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (entryPaths.isEmpty()) {
            throw new BusinessException("导出条目不能为空");
        }
        if (entryPaths.size() > properties.getUnzip().getMaxEntries()) {
            throw new BusinessException("导出条目数超过限制");
        }
        for (String entryPath : entryPaths) {
            String reason = this.validatePath(entryPath);
            if (reason != null) {
                throw new BusinessException("非法条目路径：" + reason);
            }
        }

        Map<String, Object> payload = this.basePayload(file.getFileKey());
        payload.put("type", "EXPORT");
        payload.put("entryPaths", entryPaths);
        payload.put("purpose", "DOWNLOAD");
        String token = this.sign(payload);

        ArchiveTokenVO vo = new ArchiveTokenVO();
        vo.setToken(token);
        vo.setUrl("/api/system/file/unzip/export?token=" + this.encode(token));
        vo.setExpiresIn(properties.getUnzip().getTokenTtlSeconds());
        vo.setViewer("download");
        vo.setFileName("unzip-export.zip");
        return vo;
    }

    @Override
    public ArchiveContext verify(String token) {
        if (StrUtil.isBlank(token)) {
            throw new BusinessException("临时令牌不能为空");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            throw new BusinessException("临时令牌格式错误");
        }
        byte[] expected = this.hmac(parts[0].getBytes(StandardCharsets.UTF_8));
        byte[] actual;
        try {
            actual = Base64.getUrlDecoder().decode(parts[1]);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("临时令牌签名错误");
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new BusinessException("临时令牌签名错误");
        }

        Map<String, Object> payload;
        try {
            payload = MAPPER.readValue(Base64.getUrlDecoder().decode(parts[0]), Map.class);
        } catch (Exception e) {
            throw new BusinessException("临时令牌内容错误");
        }
        Object exp = payload.get("exp");
        if (!(exp instanceof Number) || ((Number) exp).longValue() < System.currentTimeMillis()) {
            throw new BusinessException("临时令牌已过期");
        }

        String type = String.valueOf(payload.get("type"));
        String fileKey = String.valueOf(payload.get("fileKey"));
        String entryPath = payload.get("entryPath") == null ? null : String.valueOf(payload.get("entryPath"));
        String purpose = payload.get("purpose") == null ? "DOWNLOAD" : String.valueOf(payload.get("purpose"));
        List<String> entryPaths = new ArrayList<>();
        Object rawPaths = payload.get("entryPaths");
        if (rawPaths instanceof List) {
            for (Object item : (List<?>) rawPaths) {
                entryPaths.add(String.valueOf(item));
            }
        }
        return new ArchiveContext(fileKey, entryPath, entryPaths, purpose);
    }

    private FileEntity requireFile(String fileKey) {
        if (!properties.getUnzip().isEnabled()) {
            throw new BusinessException("服务端解压未启用");
        }
        FileEntity file = fileService.getByFileKey(fileKey);
        if (file == null) {
            throw new BusinessException("文件不存在");
        }
        if (!"zip".equalsIgnoreCase(StrUtil.blankToDefault(file.getFileType(), ""))) {
            throw new BusinessException("仅支持 ZIP 压缩包");
        }
        return file;
    }

    private Map<String, Object> basePayload(String fileKey) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fileKey", fileKey);
        payload.put("exp", System.currentTimeMillis() + properties.getUnzip().getTokenTtlSeconds() * 1000L);
        payload.put("nonce", UUID.randomUUID().toString().replace("-", ""));
        return payload;
    }

    private String sign(Map<String, Object> payload) {
        try {
            String json = MAPPER.writeValueAsString(payload);
            String body = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(json.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(this.hmac(body.getBytes(StandardCharsets.UTF_8)));
            return body + "." + signature;
        } catch (Exception e) {
            throw new BusinessException("生成临时令牌失败");
        }
    }

    private byte[] hmac(byte[] data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(
                    properties.getPreview().getTokenSecret().getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM));
            return mac.doFinal(data);
        } catch (Exception e) {
            throw new BusinessException("临时令牌签名失败");
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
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
        for (String segment : normalized.split("/")) {
            if ("..".equals(segment)) {
                return "非法路径穿越";
            }
        }
        return null;
    }
}
