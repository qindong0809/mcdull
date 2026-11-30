package io.gitee.dqcer.mcdull.framework.spi.security;

/**
 * 内部调用凭证提供者。
 *
 * <p>把"我来自平台内部"这件事与具体传输方式解耦：
 * <ul>
 *   <li>提供方（starter-security）负责凭证的签发与缓存，不认识 Feign / RestTemplate；</li>
 *   <li>消费方（starter-feign 等传输层）负责在合适的请求上附加请求头，不认识 Sa-Token。</li>
 * </ul>
 *
 * <p>本接口只描述"形状"（头名、值、是否可用），不包含任何具体凭证或路径策略：
 * 哪些请求算内部调用由消费方按自己的协议判定（例如 Feign 侧按 {@code /inner} 前缀限定），
 * 避免把框架取值写进 SPI。
 *
 * @author dqcer
 */
public interface InternalCredentialProvider {

    /**
     * 当前是否可用。
     *
     * @return false 时消费方不应注入任何头
     */
    boolean enabled();

    /**
     * 凭证所在的请求头名称。
     *
     * @return 请求头名
     */
    String headerName();

    /**
     * 当前凭证值。
     *
     * @return 凭证；为空表示暂时取不到，消费方应放弃注入而不是发送空头
     */
    String credential();
}
