package io.github.gabriell915.shortlink.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import io.github.gabriell915.shortlink.architecture.invalid.InvalidApplication;
import io.github.gabriell915.shortlink.architecture.valid.ValidApplication;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ArchitectureRulesTest {

    private static final JavaClasses VALID = new ClassFileImporter().importPackagesOf(ValidApplication.class);
    private static final JavaClasses INVALID = new ClassFileImporter().importPackagesOf(InvalidApplication.class);
    private static final Pattern OFFENDER = Pattern.compile("^\\w+ <([\\w.]*\\.[A-Z]\\w*)");

    @Test
    void layersPointInward() {
        assertRule(
                ArchitectureRules::layersPointInward,
                "api.LinkController",
                "service.LinkService",
                "domain.Link",
                "domain.LinkRepository");
    }

    @Test
    void classesLiveInALayer() {
        assertRule(ArchitectureRules::classesLiveInALayer, "LinkConfiguration", "util.ErrorResponse");
    }

    @Test
    void dependenciesArriveByConstructor() {
        assertRule(
                ArchitectureRules::dependenciesArriveByConstructor,
                "api.CrudController",
                "api.LinkController",
                "api.LinkSearchController",
                "service.LinkService");
    }

    @Test
    void dtosAreRecords() {
        assertRule(ArchitectureRules::dtosAreRecords, "service.dto.LinkUpdateDto");
    }

    @Test
    void exceptionTextStaysInside() {
        assertRule(
                ArchitectureRules::exceptionTextStaysInside,
                "api.LinkExceptionHandler",
                "api.LinkExceptionMapper",
                "api.LinkExceptionPrinter");
    }

    @Test
    void entitiesHaveNoSetters() {
        assertRule(ArchitectureRules::entitiesHaveNoSetters, "domain.BaseEntity", "domain.Link");
    }

    @Test
    void requestsDeclareWhatIsRequired() {
        assertRule(ArchitectureRules::requestsDeclareWhatIsRequired, "api.LinkRequest", "api.LinkTag");
    }

    @Test
    void servicesReturnNoEntities() {
        assertRule(ArchitectureRules::servicesReturnNoEntities, "service.LinkFinder", "service.LinkLister");
    }

    private static void assertRule(Function<ArchitectureRules, ArchRule> rule, String... offenders) {
        rule.apply(new ArchitectureRules(ValidApplication.class)).check(VALID);

        assertThat(offendersOf(rule.apply(new ArchitectureRules(InvalidApplication.class))))
                .containsExactlyInAnyOrder(offenders);
    }

    private static Stream<String> offendersOf(ArchRule rule) {
        String root = InvalidApplication.class.getPackageName() + ".";
        return rule.evaluate(INVALID).getFailureReport().getDetails().stream()
                .flatMap(detail -> OFFENDER.matcher(detail).results())
                .map(match -> match.group(1))
                .map(name -> name.substring(root.length()))
                .distinct();
    }
}
