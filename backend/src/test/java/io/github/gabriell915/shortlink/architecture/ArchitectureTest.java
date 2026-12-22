package io.github.gabriell915.shortlink.architecture;

import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeArchives;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.gabriell915.shortlink.ShortlinkApplication;

@AnalyzeClasses(
        wholeClasspath = true,
        importOptions = {DoNotIncludeTests.class, DoNotIncludeArchives.class})
class ArchitectureTest {

    private static final ArchitectureRules RULES = new ArchitectureRules(ShortlinkApplication.class);

    @ArchTest
    static final ArchRule layersPointInward = RULES.layersPointInward().allowEmptyShould(true);

    @ArchTest
    static final ArchRule classesLiveInALayer = RULES.classesLiveInALayer();

    @ArchTest
    static final ArchRule dependenciesArriveByConstructor =
            RULES.dependenciesArriveByConstructor().allowEmptyShould(true);

    @ArchTest
    static final ArchRule dtosAreRecords = RULES.dtosAreRecords().allowEmptyShould(true);

    @ArchTest
    static final ArchRule exceptionTextStaysInside =
            RULES.exceptionTextStaysInside().allowEmptyShould(true);
}
