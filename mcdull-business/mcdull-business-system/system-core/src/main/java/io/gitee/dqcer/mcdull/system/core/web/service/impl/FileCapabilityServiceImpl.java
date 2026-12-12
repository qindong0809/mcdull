package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.system.core.config.FileCenterProperties;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewCapabilityVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileCapabilityService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 文件预览能力协商服务实现。
 */
@Service
public class FileCapabilityServiceImpl implements IFileCapabilityService {

    @Resource
    private FileCenterProperties properties;

    @Override
    public PreviewCapabilityVO getCapabilities() {
        PreviewCapabilityVO vo = new PreviewCapabilityVO();
        vo.setEnabled(properties.getPreview().isEnabled());
        vo.setUnzipEnabled(properties.getUnzip().isEnabled());
        vo.setConvertEnabled(properties.getConvert().isEnabled());

        long inlineMax = properties.getPreview().getMaxInlineSizeMb();
        String converter = properties.getConvert().isEnabled() ? properties.getConvert().getEngine() : null;

        add(vo, inline("jpg", "jpeg", "png", "gif", "webp", "bmp", "avif").viewer("image").maxSizeMb(inlineMax));
        add(vo, inline("pdf").viewer("pdf").range(true).maxSizeMb(inlineMax));
        add(vo, inline("mp4", "webm", "ogg", "ogv").viewer("video").range(true).maxSizeMb(inlineMax));
        add(vo, inline("mp3", "wav", "m4a", "aac", "flac", "oga").viewer("audio").range(true).maxSizeMb(inlineMax));
        add(vo, inline("txt", "log", "md", "json", "xml", "csv", "js", "ts", "jsx", "tsx", "vue", "java", "py", "go",
                "css", "scss", "less", "sql", "yml", "yaml", "properties", "ini").viewer("text").serverParse(true).maxSizeMb(inlineMax));
        add(vo, inline("xls", "xlsx", "xlsm", "xlsb").viewer("excel").inline(false).serverParse(true).maxSizeMb(50));
        add(vo, inline("doc", "docx", "ppt", "pptx").viewer("pdf").converter(converter).enabled(properties.getConvert().isEnabled()).maxSizeMb(properties.getConvert().getMaxSizeMb()));
        add(vo, inline("zip").viewer("archive").inline(false).enabled(properties.getUnzip().isEnabled()).maxSizeMb(properties.getUnzip().getMaxSourceSizeMb()));

        PreviewCapabilityVO.FileCapability svg = new PreviewCapabilityVO.FileCapability();
        svg.setViewer("download");
        svg.setEnabled(false);
        add(vo, new Builder(new String[]{"svg"}, svg));

        return vo;
    }

    @Override
    public PreviewCapabilityVO.FileCapability getCapability(String fileType) {
        if (StrUtil.isBlank(fileType)) {
            return null;
        }
        String ext = normalize(fileType);
        return getCapabilities().getTypes().get(ext);
    }

    private void add(PreviewCapabilityVO vo, Builder builder) {
        for (String ext : builder.exts) {
            vo.getTypes().put(ext, builder.capability);
        }
    }

    private String normalize(String fileType) {
        String value = fileType.trim().toLowerCase();
        int dot = value.lastIndexOf('.');
        if (dot >= 0) {
            value = value.substring(dot + 1);
        }
        return value;
    }

    private Builder inline(String... exts) {
        PreviewCapabilityVO.FileCapability capability = new PreviewCapabilityVO.FileCapability();
        capability.setEnabled(true);
        capability.setInline(true);
        capability.setRange(false);
        capability.setServerParse(false);
        return new Builder(exts, capability);
    }

    private static class Builder {
        private final String[] exts;
        private final PreviewCapabilityVO.FileCapability capability;

        private Builder(String[] exts, PreviewCapabilityVO.FileCapability capability) {
            this.exts = exts;
            this.capability = capability;
        }

        private Builder viewer(String viewer) {
            capability.setViewer(viewer);
            return this;
        }

        private Builder inline(boolean inline) {
            capability.setInline(inline);
            return this;
        }

        private Builder range(boolean range) {
            capability.setRange(range);
            return this;
        }

        private Builder serverParse(boolean serverParse) {
            capability.setServerParse(serverParse);
            return this;
        }

        private Builder converter(String converter) {
            capability.setConverter(converter);
            return this;
        }

        private Builder enabled(boolean enabled) {
            capability.setEnabled(enabled);
            return this;
        }

        private Builder maxSizeMb(long maxSizeMb) {
            capability.setMaxSizeMb(maxSizeMb);
            return this;
        }
    }
}
