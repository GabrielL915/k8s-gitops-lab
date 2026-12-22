package io.github.gabriell915.shortlink.architecture;

import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.gabriell915.shortlink.ShortlinkApplication;

@AnalyzeClasses(packagesOf = ShortlinkApplication.class, importOptions = DoNotIncludeTests.class)
class ArchitectureTest {

    private static final ArchitectureRules RULES = new ArchitectureRules(ShortlinkApplication.class);

    @ArchTest
    static final ArchRule layersPointInward = RULES.layersPointInward().allowEmptyShould(true);
}
