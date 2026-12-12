package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.util.LogicCheckUtil;
import io.gitee.dqcer.mcdull.framework.oss.ObjectHead;
import io.gitee.dqcer.mcdull.framework.oss.ObjectStoragePort;
import io.gitee.dqcer.mcdull.system.core.config.FileCenterProperties;
import io.gitee.dqcer.mcdull.system.core.model.dto.PreviewTokenCreateDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewCapabilityVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewTokenVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileCapabilityService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFilePreviewTokenService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 自包含短时预览令牌服务，令牌通过 HMAC 签名，无需服务端会话存储。
 */
@Service
public class FilePreviewTokenServiceImpl implements IFilePreviewTokenService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long MB = 1024L * 1024L;

    @Resource
    private FileCenterProperties properties;
    @Resource
    private IFileService fileService;
    @Resource
    private IFileCapabilityService fileCapabilityService;
    @Resource
    private ObjectStoragePort objectStoragePort;

    @Override
    public PreviewTokenVO create(PreviewTokenCreateDTO dto) {
        if (!properties.getPreview().isEnabled()) {
            throw new BusinessException("文件预览功能未启用");
        }
        FileEntity file = fileService.getByFileKey(dto.getFileKey());
        if (file == null) {
            LogicCheckUtil.throwDataNotExistException(dto.getFileKey());
        }

        ObjectHead head = objectStoragePort.headByKey(dto.getFileKey());
        if (head.getSize() > properties.getPreview().getMaxInlineSizeMb() * MB) {
            throw new BusinessException("文件超过在线预览大小限制，请下载后查看");
        }

        int ttl = properties.getPreview().getTokenTtlSeconds();
        long expireAt = System.currentTimeMillis() + ttl * 1000L;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fileKey", dto.getFileKey());
        payload.put("userId", String.valueOf(UserContextHolder.userId()));
        payload.put("tenantId", String.valueOf(UserContextHolder.current().getTenantId()));
        payload.put("purpose", StrUtil.blankToDefault(dto.getPurpose(), "INLINE"));
        payload.put("exp", expireAt);
        payload.put("nonce", UUID.randomUUID().toString().replace("-", ""));

        String token = this.sign(payload);
        PreviewCapabilityVO.FileCapability capability = fileCapabilityService.getCapability(file.getFileType());

        PreviewTokenVO vo = new PreviewTokenVO();
        vo.setToken(token);
        vo.setInlineUrl("/api/system/file/preview/inline?token=" +
                URLEncoder.encode(token, StandardCharsets.UTF_8));
        vo.setExpiresIn(ttl);
        vo.setViewer(capability == null ? "download" : capability.getViewer());
        vo.setSize(head.getSize());
        vo.setContentType(StrUtil.blankToDefault(head.getContentType(), "application/octet-stream"));
        return vo;
    }

    @Override
    public PreviewContext verify(String token) {
        if (StrUtil.isBlank(token)) {
            throw new BusinessException("预览令牌不能为空");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            throw new BusinessException("预览令牌格式错误");
        }
        byte[] expected = this.hmac(parts[0].getBytes(StandardCharsets.UTF_8));
        byte[] actual;
        try {
            actual = Base64.getUrlDecoder().decode(parts[1]);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("预览令牌签名错误");
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new BusinessException("预览令牌签名错误");
        }

        Map<String, Object> payload;
        try {
            byte[] json = Base64.getUrlDecoder().decode(parts[0]);
            payload = MAPPER.readValue(json, Map.class);
        } catch (Exception e) {
            throw new BusinessException("预览令牌内容错误");
        }

        Object exp = payload.get("exp");
        if (!(exp instanceof Number) || ((Number) exp).longValue() < System.currentTimeMillis()) {
            throw new BusinessException("预览令牌已过期");
        }
        String tokenUser = String.valueOf(payload.get("userId"));
        String tokenTenant = String.valueOf(payload.get("tenantId"));
        if (!tokenUser.equals(String.valueOf(UserContextHolder.userId()))
                || !tokenTenant.equals(String.valueOf(UserContextHolder.current().getTenantId()))) {
            throw new BusinessException("预览令牌无权访问");
        }

        return new PreviewContext(
                String.valueOf(payload.get("fileKey")),
                String.valueOf(payload.get("purpose")));
    }

    private String sign(Map<String, Object> payload) {
        try {
            String json = MAPPER.writeValueAsString(payload);
            String body = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(json.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(this.hmac(body.getBytes(StandardCharsets.UTF_8)));
            return body + "." + signature;
        } catch (JsonProcessingException e) {
            throw new BusinessException("生成预览令牌失败");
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
            throw new BusinessException("预览令牌签名失败");
        }
    }
}
