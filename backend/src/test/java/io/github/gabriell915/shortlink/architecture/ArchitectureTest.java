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
    static final ArchRule layersPointInward = RULES.layersPointInward();

    @ArchTest
    static final ArchRule classesLiveInALayer = RULES.classesLiveInALayer();

    @ArchTest
    static final ArchRule dependenciesArriveByConstructor = RULES.dependenciesArriveByConstructor();

    @ArchTest
    static final ArchRule dtosAreRecords = RULES.dtosAreRecords();

    @ArchTest
    static final ArchRule exceptionTextStaysInside = RULES.exceptionTextStaysInside();

    @ArchTest
    static final ArchRule entitiesHaveNoSetters = RULES.entitiesHaveNoSetters();

    @ArchTest
    static final ArchRule requestsDeclareWhatIsRequired = RULES.requestsDeclareWhatIsRequired();

    @ArchTest
    static final ArchRule servicesReturnNoEntities = RULES.servicesReturnNoEntities();
}
