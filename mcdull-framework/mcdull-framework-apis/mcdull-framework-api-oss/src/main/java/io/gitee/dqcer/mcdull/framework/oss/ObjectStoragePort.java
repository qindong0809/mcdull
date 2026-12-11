package io.gitee.dqcer.mcdull.framework.oss;

/**
 * 对象存储端口。
 *
 * <p>业务侧只依赖本端口，不感知具体存储后端与 SDK。
 */
public interface ObjectStoragePort {

    StoredObject upload(ObjectUploadCommand command);

    ObjectContent download(String accessUrl);

    ObjectContent downloadByKey(String key);

    void delete(String accessUrl);

    void deleteByKey(String key);

    String toAccessUrl(String key);

    String parseObjectKey(String accessUrl);
}
