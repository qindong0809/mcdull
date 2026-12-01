package io.gitee.dqcer.mcdull.framework.enforcer;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * framework 层架构守护。
 *
 * <p>业务模块各自有 *ArchitectureTest，但扫描范围只覆盖 io.gitee.dqcer.mcdull.&lt;业务&gt;，
 * framework 层的编码规范此前无人守护。本测试把守护扩展到 framework 全包。
 *
 * <p>标准输出与泛型异常均已清零，两条规则都直接声明、零容忍：任何违规都会阻断构建。
 */
@AnalyzeClasses(
        packages = "io.gitee.dqcer.mcdull.framework",
        importOptions = ImportOption.DoNotIncludeTests.class)
class FrameworkArchitectureTest {

    @ArchTest
    static final ArchRule NO_STANDARD_STREAMS = ArchitectureEnforcer.noStandardStreamsRule();

    @ArchTest
    static final ArchRule NO_GENERIC_EXCEPTIONS = ArchitectureEnforcer.noGenericExceptionsRule();
}
