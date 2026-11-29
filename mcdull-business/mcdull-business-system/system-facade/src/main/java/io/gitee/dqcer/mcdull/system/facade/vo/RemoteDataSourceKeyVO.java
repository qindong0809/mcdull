package io.gitee.dqcer.mcdull.system.facade.vo;

import lombok.Data;

/**
 * 数据源 AES 密钥下发传输对象。
 *
 * <p>{@code key} 为 Base32 编码后的文本，不是明文裸传；
 * 仅用于内部接口启动时一次性下发，接收方解码后只在内存中持有。</p>
 *
 * @author dqcer
 */
@Data
public class RemoteDataSourceKeyVO {

    /** Base32 编码后的 32 字节 AES key。 */
    private String key;

    /** 密钥版本，写入新密文前缀，例如 v1。 */
    private String keyVersion;
}
