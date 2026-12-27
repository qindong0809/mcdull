package io.gitee.dqcer.mcdull.framework.security;

import cn.dev33.satoken.strategy.SaAnnotationStrategy;
import cn.dev33.satoken.strategy.SaStrategy;
import cn.dev33.satoken.util.SaFoxUtil;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Configuration;

/**
 * 注释身份验证配置
 *
 * @author dqcer
 * @since 2025/08/29
 */
@Configuration
public class AnnotationAuthConfig {

    @Resource
    private MessageSource messageSource;

    @PostConstruct
    public void rewriteSaStrategy() {
        // 重写 SaCheckELRootMap 扩展函数，增加注解鉴权 EL 表达式可使用的根对象
        SaAnnotationStrategy.instance.checkELRootMapExtendFunction = rootMap -> {
            rootMap.put("stpAdmin", StpKit.ADMIN);
        };
        // Sa-Token 默认 hasElement 用 SaFoxUtil.vagueMatch 做通配匹配，"*:*:*" 含两个冒号，
        // 只能匹配三段及以上权限码（如 system:user:export），匹配不到 ticket:read 这类两段码。
        // 租户管理员的 ALL_CODE="*:*:*" 因此会被误判无权限，这里补齐超级权限通配语义，
        // 其余匹配规则保持 sa-token 默认行为不变。
        SaStrategy.instance.setHasElement((list, element) -> {
            if (list == null || list.isEmpty()) {
                return false;
            }
            if (list.contains(GlobalConstant.ALL_CODE) || list.contains("*")) {
                return true;
            }
            if (list.contains(element)) {
                return true;
            }
            for (String item : list) {
                if (SaFoxUtil.vagueMatch(item, element)) {
                    return true;
                }
            }
            return false;
        });
    }
}
