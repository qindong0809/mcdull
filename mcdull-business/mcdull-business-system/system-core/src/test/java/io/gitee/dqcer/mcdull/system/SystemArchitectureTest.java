package io.gitee.dqcer.mcdull.system;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.framework.enforcer.ArchitectureEnforcer;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;

/**
 * system 模块架构守护测试。
 *
 * <p>不排除 jar：system-api 以 jar 形式进入测试 classpath。
 * jar 是否真正加载由 {@link #API_CLASSES_LOADED} 自动校验，不再依赖注释维持。
 * 架构规则采用零容忍策略，任何违规都会导致构建失败。
 */
@AnalyzeClasses(
        packages = "io.gitee.dqcer.mcdull.system",
        importOptions = ImportOption.DoNotIncludeTests.class)
class SystemArchitectureTest {

    @ArchTest
    static final ArchRule API_CLASSES_LOADED = ArchitectureEnforcer.apiClassesLoadedRule();

    @ArchTest
    static final ArchRule LAYER_CALL_RULES = ArchitectureEnforcer.layerChecks();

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
    static final ArchRule ENUM_NAMING_RULES = ArchitectureEnforcer.enumNamingRules();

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

    @ArchTest
    static final ArchRule NO_LEGACY_AUDIT_OVERLOADS = ArchRuleDefinition.noClasses()
            .should().callMethod(IBizAuditService.class, "saveByAddEnum", String.class, Integer.class, Audit.class)
            .orShould().callMethod(IBizAuditService.class, "saveByUpdateEnum", String.class, Integer.class, Audit.class, Audit.class)
            .orShould().callMethod(IBizAuditService.class, "saveByDeleteEnum", String.class, Integer.class, String.class)
            .because("审计写入必须显式传操作人与目录码；旧重载会静默兜底为 system 目录，已标记待移除");
}
