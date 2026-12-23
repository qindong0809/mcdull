package io.gitee.dqcer.mcdull.assistant;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.gitee.dqcer.mcdull.framework.enforcer.ArchitectureEnforcer;

/**
 * assistant 模块架构守护测试。
 *
 * <p>与 ticket 同标准零容忍，但不声明 {@code layerChecks()} 与 {@code enumNamingRules()}：
 * enforcer 的 {@code layerChecks()} 将 Mapper 设为必选层，而 assistant 首期不直连任何数据库、
 * 也没有业务枚举；为通过守护而造空 Mapper/枚举属于架构退化，故按模块实际角色声明 16 条适用规则。</p>
 */
@AnalyzeClasses(
        packages = "io.gitee.dqcer.mcdull.assistant",
        importOptions = ImportOption.DoNotIncludeTests.class)
class AssistantArchitectureTest {

    @ArchTest
    static final ArchRule API_CLASSES_LOADED = ArchitectureEnforcer.apiClassesLoadedRule();

    @ArchTest
    static final ArchRule ENTITY_MUST_NOT_LEAK_TO_CONTROLLER =
            ArchitectureEnforcer.entityMustNotLeakToControllerRule();

    @ArchTest
    static final ArchRule MAPPER_NAMING_RULES = ArchitectureEnforcer.mapperNamingRules();

    @ArchTest
    static final ArchRule DTO_NAMING_RULES = ArchitectureEnforcer.dtoNamingRules();

    @ArchTest
    static final ArchRule ENTITY_NAMING_RULES = ArchitectureEnforcer.entityNamingRules();

    @ArchTest
    static final ArchRule VO_NAMING_RULES = ArchitectureEnforcer.voNamingRules();

    @ArchTest
    static final ArchRule BO_NAMING_RULES = ArchitectureEnforcer.boNamingRules();

    @ArchTest
    static final ArchRule DTO_PLACEMENT_RULES = ArchitectureEnforcer.dtoPlacementRules();

    @ArchTest
    static final ArchRule VO_PLACEMENT_RULES = ArchitectureEnforcer.voPlacementRules();

    @ArchTest
    static final ArchRule ENTITY_PLACEMENT_RULES = ArchitectureEnforcer.entityPlacementRules();

    @ArchTest
    static final ArchRule API_MUST_NOT_DEPEND_ON_CORE = ArchitectureEnforcer.apiDependencyRules();

    @ArchTest
    static final ArchRule API_MUST_BE_PASSIVE = ArchitectureEnforcer.apiMustBePassiveRule();

    @ArchTest
    static final ArchRule STARTER_ONLY_USED_BY_BOOTSTRAP = ArchitectureEnforcer.starterOnlyUsedByBootstrapRule();

    @ArchTest
    static final ArchRule NO_STANDARD_STREAMS = ArchitectureEnforcer.noStandardStreamsRule();

    @ArchTest
    static final ArchRule NO_GENERIC_EXCEPTIONS = ArchitectureEnforcer.noGenericExceptionsRule();

    @ArchTest
    static final ArchRule NO_DEPRECATED_FRAMEWORK_ENUMS =
            ArchitectureEnforcer.businessMustNotDependOnFrameworkValueEnumsRule();
}
