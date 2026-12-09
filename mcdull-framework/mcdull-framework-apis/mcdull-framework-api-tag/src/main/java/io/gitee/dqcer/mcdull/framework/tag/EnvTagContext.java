package io.gitee.dqcer.mcdull.framework.tag;

/**
 * 环境标签上下文契约：供跨服务调用方读取当前标签并透传。
 *
 * <p>只暴露读取能力与协议常量；写入与生命周期由 starter-tag 实现，
 * 消费者（如业务服务的回调投递）只依赖本契约，不依赖 starter。</p>
 *
 * @author dqcer
 */
public interface EnvTagContext {

    /** 跨服务传递标签的请求头名 */
    String HEADER_ENV_TAG = "X-Env-Tag";

    /** 注册中心实例元数据中的标签键 */
    String META_ENV_TAG = "env-tag";

    /** 强制走公共基准实例的保留标签 */
    String DEFAULT_TAG = "default";

    /**
     * 当前线程的环境标签；无标签返回 null。
     */
    String getTag();
}
