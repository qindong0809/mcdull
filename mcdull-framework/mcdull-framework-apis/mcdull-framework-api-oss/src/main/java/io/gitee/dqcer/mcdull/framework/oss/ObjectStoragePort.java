package io.gitee.dqcer.mcdull.framework.oss;

import java.io.InputStream;
import java.util.Collection;

/**
 * 对象存储端口。
 *
 * <p>业务侧只依赖本端口，不感知具体存储后端与 SDK。
 */
public interface ObjectStoragePort {

    StoredObject upload(ObjectUploadCommand command);

    ObjectContent download(String accessUrl);

    ObjectContent downloadByKey(String key);

    /**
     * 流式读取对象内容，调用方必须关闭返回的流。
     */
    InputStream downloadStreamByKey(String key);

    /**
     * 读取对象元数据，不下载对象内容。
     */
    ObjectHead headByKey(String key);

    void delete(String accessUrl);

    void deleteByKey(String key);

    /**
     * 批量删除对象；实现方负责分片、部分失败处理以及文件记录清理。
     */
    void deleteByKeys(Collection<String> keys);

    String toAccessUrl(String key);

    String parseObjectKey(String accessUrl);
}
