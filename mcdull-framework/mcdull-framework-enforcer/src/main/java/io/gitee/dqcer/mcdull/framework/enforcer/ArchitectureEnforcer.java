package io.gitee.dqcer.mcdull.framework.enforcer;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.gitee.dqcer.mcdull.framework.base.support.Entity;
import io.gitee.dqcer.mcdull.framework.base.support.VO;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * 架构守护神规则库,提供了静态检查机制(配合单元测试使用)，杜绝线上出现不合规范的使用
 *
 * <p><b>allowEmptyShould 策略</b>：守护型规则（分层调用、Entity 泄漏、标准输出、泛型异常）
 * 用 {@code false}——0 命中意味着分析范围错误或守护失效，必须失败；角色型规则（命名、位置、
 * api/starter 边界）用 {@code true}——部分业务模块合法地没有该角色包（如 workflow 无 Manager、
 * blaze 无 api），0 命中是预期状态。<b>新增规则必须明确选择并说明原因</b>，不要照抄邻近规则。
 *
 * @author dqcer
 * @since 2022/10/04
 */
public final class ArchitectureEnforcer {

    /**
     * 业务契约包：{@code xxx-api} 模块，只放类型（接口、DTO、VO、枚举、常量），没有副作用。
     * <p>
     * 用 {@code io.gitee.dqcer.mcdull.*.api..} 而不是 {@code ..api..}：后者会命中任何带 {@code api}
     * 段的第三方包，规则的检查对象就不再只是业务契约。
     */
    public static final String API_PACKAGE = "io.gitee.dqcer.mcdull.*.api..";

    /**
     * 业务实现包：{@code xxx-core} 模块。同样不用 {@code ..core..}，避免命中
     * {@code org.springframework.core}、{@code cn.hutool.core} 等第三方包。
     */
    public static final String CORE_PACKAGE = "io.gitee.dqcer.mcdull.*.core..";

    /**
     * 远程接入包：{@code xxx-starter} 模块，引入即生效，只应被 bootstrap 引用。
     */
    public static final String STARTER_PACKAGE = "io.gitee.dqcer.mcdull.*.starter..";

    /**
     * 规则库只提供规则工厂；实际执行由各业务模块的 {@code *ArchitectureTest} 显式声明。
     * <p>
     * 曾维护过一个 {@code REQUIRED_RULES} 列表，但 ArchUnit 的 {@code @ArchTest} 字段类型必须是
     * {@code ArchRule}，不支持直接标注 {@code List<ArchRule>}，导致该列表无人消费、形同虚设。
     * 新增规则必须同步在 5 个架构测试类中声明，否则不会执行。
     */

    /**
     * api 契约类必须已进入测试 classpath。
     * <p>
     * {@code @AnalyzeClasses} 若误加 {@code DoNotIncludeJars}，{@link #API_PACKAGE} 内将无类可查，
     * {@link #apiDependencyRules()} 与 {@link #apiMustBePassiveRule()} 会 0 命中静默通过。
     * 本规则用 {@code allowEmptyShould(false)} 将"0 命中"变为失败，把原先靠注释维持的约束变成可执行检查。
     * <p>
     * 仅适用于有 api 模块的业务（system / workflow / demo）。blaze、focus 没有 api 模块，
     * 不应声明本规则及两条 api 规则。
     *
     * @return 类加载校验规则
     */
    public static ArchRule apiClassesLoadedRule() {
        return classes()
                .that().resideInAPackage(API_PACKAGE)
                .should().haveNameMatching(".*")
                .allowEmptyShould(false)
                .as("api 契约类必须已进入测试 classpath（禁止排除 jar）");
    }


    /**
     * 层级调用规则
     * <p>
     * 注意：{@code LayeredArchitecture.as(..)} 会覆盖整条复合规则的描述，只有最后一次生效，
     * 因此此处只在链尾调用一次，不要把各层的说明写成多个 {@code as(..)}。
     *
     * @return {@link ArchRule}
     */
    public static ArchRule layerChecks() {
        return layeredArchitecture()
                .consideringAllDependencies()
                .layer("Controller").definedBy("..web.controller..")
                .optionalLayer("Entry").definedBy("..web.feign..", "..web.def..", "..flow..", "..config..")
                .layer("Service").definedBy("..web.service..", "io.gitee.dqcer.mcdull.*.core.application..")
                .optionalLayer("Manager").definedBy("..web.manager..")
                .layer("Mapper").definedBy("..web.mapper..")

                .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Entry", "Manager")
                .whereLayer("Manager").mayOnlyBeAccessedByLayers("Service", "Entry")
                .whereLayer("Mapper").mayOnlyBeAccessedByLayers("Service", "Manager")
                .as("分层调用约束：Controller 不得被任何层访问；Service 可被 Controller/Entry/Manager 调用；"
                        + "Manager 可被 Service/Entry 调用；仅 Service/Manager 可调用 Mapper")
                .because("Entry 是对外/对框架的入口与基础设施适配（Feign 服务端、本地 SPI 实现、流程编排、监听器、"
                        + "定时任务、序列化器与常量），其中序列化器和常量会被 model 反向引用，因此 Entry 本身不作为被访问方约束；"
                        + "MyBatis-Plus 的 ServiceImpl<M,T> 使 Service 必然直接依赖 Mapper，"
                        + "Repository 包装层只存在于代码生成模板，手写链路不经过它")
                .allowEmptyShould(false);
    }

    /**
     * 模型边界规则：Controller 公共方法不得以 Entity（或实现 Entity 标记接口的类型）作为返回类型。
     * <p>
     * 防止表结构与内部字段（如 loginPwd、usedPassword）随响应外泄；Controller 应返回 VO / DTO。
     * <p>
     * 已知边界：本规则检查方法的原始返回类型，因此能拦截 {@code UserEntity get()}，
     * 但不能识别 {@code Result<UserEntity>} 之类泛型参数中的 Entity——该场景由 code review 与
     * {@code doc/架构分层与依赖治理规范.md} 第七节共同覆盖，避免为单一规则引入复杂的泛型递归解析。
     *
     * @return {@link ArchRule}
     */
    public static ArchRule entityMustNotLeakToControllerRule() {
        return noClasses()
                .that()
                .resideInAPackage("..web.controller..")
                .should(new ArchCondition<JavaClass>("not return Entity from public methods") {
                    @Override
                    public void check(JavaClass javaClass, ConditionEvents events) {
                        for (JavaMethod method : javaClass.getMethods()) {
                            if (!method.getModifiers().contains(JavaModifier.PUBLIC)) {
                                continue;
                            }
                            JavaClass returnType = method.getRawReturnType();
                            boolean isEntity = returnType.getName().equals(Entity.class.getName())
                                    || returnType.getInterfaces().stream()
                                            .anyMatch(i -> i.getName().equals(Entity.class.getName()));
                            if (isEntity) {
                                events.add(SimpleConditionEvent.violated(method,
                                        method.getDescription() + " returns Entity " + returnType.getName()));
                            }
                        }
                    }
                })
                .allowEmptyShould(false)
                .as("Controller 公共方法不得返回 Entity（含实现 Entity 标记接口的类型）")
                .because("Entity 携带表结构与敏感字段，必须转换为 VO/DTO 后才能出 Controller 边界");
    }

    /**
     * mapper 层命名规则
     *
     * @return {@link ArchRule}
     */
    public static ArchRule mapperNamingRules() {
        return classes()
                .that()
                .resideInAPackage("..mapper..")
                .should()
                .haveSimpleNameEndingWith("Mapper")
                .allowEmptyShould(true)
                .as("mapper 层下的类应该以'Mapper'结尾");
    }

    /**
     * 持久化对象命名规则：按包判定，不看标记接口
     *
     * @return {@link ArchRule}
     */
    public static ArchRule entityNamingRules() {
        return roleNamingRule("..entity..", "Entity");
    }

    /**
     * dto 命名规则：按包判定，不看标记接口
     *
     * @return {@link ArchRule}
     */
    public static ArchRule dtoNamingRules() {
        return roleNamingRule("..dto..", "DTO");
    }

    /**
     * vo 命名规则：按包判定，不看标记接口
     *
     * @return {@link ArchRule}
     */
    public static ArchRule voNamingRules() {
        return classes()
                .that().resideInAPackage("..vo..")
                .and().resideOutsideOfPackage(API_PACKAGE)
                .and().areNotNestedClasses()
                .and().doNotHaveSimpleName("package-info")
                .should().haveSimpleNameEndingWith("VO").allowEmptyShould(true)
                .as("..vo.. 包下的类名应该以'VO'结尾（api 契约层除外："
                        + "契约结果对象按业务语义命名，如 StartProcessResult）");
    }

    /**
     * bo 命名规则：按包判定，不看标记接口
     *
     * @return {@link ArchRule}
     */
    public static ArchRule boNamingRules() {
        return roleNamingRule("..bo..", "BO");
    }

    /**
     * 按包判定的角色命名规则。
     * <p>
     * 必须排除 {@code package-info} 与 Lombok {@code @Builder} 生成的嵌套 builder：
     * 前者是包级元数据类，后者的名字由外层类名拼 {@code Builder} 决定，两者都不受业务命名约定支配。
     * 这里用 {@code areNotNestedClasses} 而不是 {@code areNotInnerClasses}：
     * Lombok 生成的是 static nested class，不属于 Java 语义的 inner class，后者一条也排除不掉。
     *
     * @param packagePattern 角色包
     * @param suffix         要求的类名后缀
     * @return {@link ArchRule}
     */
    private static ArchRule roleNamingRule(String packagePattern, String suffix) {
        return classes()
                .that().resideInAPackage(packagePattern)
                .and().areNotNestedClasses()
                .and().doNotHaveSimpleName("package-info")
                .should().haveSimpleNameEndingWith(suffix).allowEmptyShould(true)
                .as(String.format("%s 包下的类名应该以'%s'结尾", packagePattern, suffix));
    }

    /**
     * 持久化对象位置规则：标记接口只用来判定角色归属，不用来判定命名。
     * <p>
     * {@code implement(..)} 取的是传递闭包，所以 {@code VO extends XxxEntity} 会被抓成
     * 「视图对象不该是持久化对象」——这是真实缺陷；而把同一条判断写成命名规则，
     * 报出来的却是「你名字没起对」，方向错，还会连累 {@code XxxQueryDTO extends PagedDTO}
     * 这类完全合法的继承。
     *
     * @return {@link ArchRule}
     */
    public static ArchRule entityPlacementRules() {
        return classes().that().implement(Entity.class)
                .should().resideInAPackage("..entity..").allowEmptyShould(true)
                .as("实现 Entity 标记接口的类应位于 ..entity.. 包下");
    }

    /**
     * dto 位置规则
     *
     * @return {@link ArchRule}
     */
    public static ArchRule dtoPlacementRules() {
        return classes().that().implement(DTO.class)
                .should().resideInAPackage("..dto..").allowEmptyShould(true)
                .as("实现 DTO 标记接口的类应位于 ..dto.. 包下");
    }

    /**
     * vo 位置规则
     *
     * @return {@link ArchRule}
     */
    public static ArchRule voPlacementRules() {
        return classes().that().implement(VO.class)
                .and().resideOutsideOfPackage(API_PACKAGE)
                .should().resideInAPackage("..vo..").allowEmptyShould(true)
                .as("实现 VO 标记接口的类应位于 ..vo.. 包下（api 契约层除外："
                        + "api 中的传输对象作为 VO 基类被 UserVO extends UserDTO 复用，位置由契约层约定）");
    }


    /**
     * enum命名规则
     *
     * @return {@link ArchRule}
     */
    public static ArchRule enumNamingRules() {
        return classes().that().areEnums().should().haveSimpleNameEndingWith("Enum").as("枚举类应该以'Enum'结尾");
    }

    /**
     * api 依赖规则：对外契约包(api)只允许被实现包(core)和远程接入包(starter)依赖，不得反向依赖，
     * 且 api 与 core 必须使用不同包名，杜绝拆分包(Split Package)
     *
     * @return {@link ArchRule}
     */
    public static ArchRule apiDependencyRules() {
        return noClasses()
                .that().resideInAPackage(API_PACKAGE)
                .should().dependOnClassesThat().resideInAnyPackage(CORE_PACKAGE, STARTER_PACKAGE)
                .allowEmptyShould(true)
                .as("api 契约包不得依赖 core 实现包与 starter 远程接入包（防止 Split Package 复发）");
    }

    /**
     * api 被动性规则：契约包只放类型，不得出现会注册 Bean 的类。
     * <p>
     * 包级依赖规则约束不了"在契约模块里塞一个 {@code @AutoConfiguration}"，而这正是契约模块
     * 退化成 SDK 的入口：消费方只想要类型，却连带启用了行为。{@code @Configuration}、
     * {@code @AutoConfiguration}、{@code @Service}、{@code @RestController} 都以 {@code @Component}
     * 为元注解，一条规则即可覆盖。注解按全限定名匹配，enforcer 不依赖 Spring。
     * <p>
     * 需要注册的 fallback、SPI 适配器、自动装配一律放 {@code xxx-starter}。
     *
     * @return {@link ArchRule}
     */
    public static ArchRule apiMustBePassiveRule() {
        return noClasses()
                .that().resideInAPackage(API_PACKAGE)
                .should().beMetaAnnotatedWith("org.springframework.stereotype.Component")
                .allowEmptyShould(true)
                .as("api 契约包不得包含 Spring 组件（@Component / @Configuration / @AutoConfiguration 等）")
                .because("api 只放类型；会注册 Bean 的代码放 xxx-starter，由 bootstrap 引入");
    }

    /**
     * starter 只能由 bootstrap 引用。
     * <p>
     * 架构测试位于 core 模块，分析范围不含 bootstrap 启动类，因此范围内任何类引用 starter
     * 都说明 core 越过 bootstrap 直接依赖了远程接入实现。
     *
     * @return {@link ArchRule}
     */
    public static ArchRule starterOnlyUsedByBootstrapRule() {
        return noClasses()
                .that().resideOutsideOfPackage(STARTER_PACKAGE)
                .should().dependOnClassesThat().resideInAPackage(STARTER_PACKAGE)
                .allowEmptyShould(true)
                .as("starter 只能由 bootstrap 引用，api / core 不得依赖 starter");
    }

    /**
     * 禁止访问标准输出流
     *
     * @return {@link ArchRule}
     */
    public static ArchRule noStandardStreamsRule() {
        return GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS
                .as("禁止使用 e.printStackTrace, System.err/System.out")
                .allowEmptyShould(false);
    }

    /**
     * 禁止抛出泛型异常
     *
     * @return {@link ArchRule}
     */
    public static ArchRule noGenericExceptionsRule() {
        return GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS
                .as("不能直接抛出 Throwable、Exception、RuntimeException异常")
                .allowEmptyShould(false);
    }

    /**
     * 业务代码不得依赖 framework 中的取值枚举。
     * <p>
     * InactiveEnum / SexEnum 已从 framework 删除并迁至 business-common。本规则守住边界：
     * 未来若有人把业务取值枚举加回 framework 并被业务引用，立即失败。
     * 零引用是目标状态，因此 {@code allowEmptyShould(true)}。
     *
     * @return {@link ArchRule}
     */
    public static ArchRule businessMustNotDependOnFrameworkValueEnumsRule() {
        return noClasses()
                .that().resideInAPackage("io.gitee.dqcer.mcdull..")
                .should(new ArchCondition<JavaClass>("not depend on framework value enums") {
                    @Override
                    public void check(JavaClass javaClass, ConditionEvents events) {
                        javaClass.getDirectDependenciesFromSelf().stream()
                                .filter(d -> d.getTargetClass().getPackageName()
                                        .equals("io.gitee.dqcer.mcdull.framework.web.enums"))
                                .filter(d -> d.getTargetClass().getSimpleName().matches("(InactiveEnum|SexEnum)"))
                                .forEach(d -> events.add(SimpleConditionEvent.violated(javaClass,
                                        javaClass.getDescription() + " depends on "
                                                + d.getTargetClass().getDescription())));
                    }
                })
                .allowEmptyShould(true)
                .as("业务代码不得依赖 framework 中的取值枚举")
                .because("业务取值已迁至 business-common，framework 不得再容纳业务枚举");
    }



}
