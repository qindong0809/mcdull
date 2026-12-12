package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewCapabilityVO;

/**
 * 文件预览能力协商服务。
 */
public interface IFileCapabilityService {

    /**
     * 获取当前部署支持的全部预览能力。
     */
    PreviewCapabilityVO getCapabilities();

    /**
     * 获取单个扩展名的预览能力，不支持时返回 null。
     */
    PreviewCapabilityVO.FileCapability getCapability(String fileType);
}
