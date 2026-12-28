package io.github.gabriell915.shortlink.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaAccess.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeArchives;
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import io.github.gabriell915.shortlink.ShortlinkApplication;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import org.springframework.beans.factory.annotation.Autowired;

@AnalyzeClasses(
        wholeClasspath = true,
        importOptions = {DoNotIncludeTests.class, DoNotIncludeArchives.class})
class ArchitectureTest {

    private static final String ROOT = "io.github.gabriell915.shortlink";
    private static final String HTTP = ROOT + ".*.http..";
    private static final String SERVICE = ROOT + ".*.service..";
    private static final String REPOSITORY = ROOT + ".*.repository..";
    private static final String DOMAIN = ROOT + ".*.domain..";
    private static final String DTO = ROOT + ".*.service.dto..";
    private static final String SHARED = ROOT + ".shared..";

    @ArchTest
    static final ArchRule layersPointInward = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("http")
            .definedBy(HTTP)
            .layer("service")
            .definedBy(SERVICE)
            .layer("repository")
            .definedBy(REPOSITORY)
            .layer("domain")
            .definedBy(DOMAIN)
            .whereLayer("http")
            .mayOnlyAccessLayers("service")
            .whereLayer("service")
            .mayOnlyAccessLayers("repository", "domain")
            .whereLayer("repository")
            .mayOnlyAccessLayers("domain")
            .whereLayer("domain")
            .mayNotAccessAnyLayer()
            .as("`http` só usa `service`, `service` usa `repository` e `domain`, `repository` só usa `domain`, "
                    + "e `domain` não usa nenhuma das outras. Se o controller precisa de um dado, crie um caso de uso "
                    + "em `service` que devolva um record de `service.dto`.");

    @ArchTest
    static final ArchRule sharedKnowsNoFeature = noClasses()
            .that()
            .resideInAPackage(SHARED)
            .should()
            .dependOnClassesThat(resideInAPackage(ROOT + "..").and(not(resideInAPackage(SHARED))))
            .as("`shared` não usa nenhum assunto, como `link`. O que só serve a um assunto fica na pasta dele.");

    @ArchTest
    static final ArchRule classesLiveInALayer = classes()
            .should()
            .resideInAnyPackage(HTTP, SERVICE, REPOSITORY, DOMAIN, SHARED)
            .orShould()
            .be(ShortlinkApplication.class)
            .as("Classe fica na pasta do assunto, em `http`, `service`, `repository` ou `domain`, "
                    + "ou em `shared` se serve a todos. No pacote raiz fica só a classe da aplicação.");

    @ArchTest
    static final ArchRule dependenciesArriveByConstructor = CompositeArchRule.of(NO_CLASSES_SHOULD_USE_FIELD_INJECTION)
            .and(noMethods().should().beAnnotatedWith(Autowired.class))
            .as("Sem injeção em campo nem em setter. Receba a dependência pelo construtor e guarde em um campo "
                    + "`private final`. `@Value` vai no parâmetro do construtor.");

    @ArchTest
    static final ArchRule dtosAreRecords = classes()
            .that()
            .resideInAPackage(DTO)
            .should()
            .beRecords()
            .as("DTO é `record`: imutável e sem setter. Outro tipo de classe não fica em `service.dto`. "
                    + "Caso de uso e mapper ficam em `service`, exceção fica em `service.exception`.");

    @ArchTest
    static final ArchRule exceptionTextStaysInside = noClasses()
            .that()
            .resideInAPackage(HTTP)
            .should()
            .accessTargetWhere(target(owner(assignableTo(Throwable.class)))
                    .and(target(nameMatching("getMessage|getLocalizedMessage|toString"))))
            .as("O texto da exceção não vai para o cliente, porque pode expor SQL e nomes internos. "
                    + "O handler em `shared.http` devolve um `ProblemDetail` com texto escrito para quem chama. "
                    + "Para registrar a falha, passe a exceção inteira ao logger.");

    @ArchTest
    static final ArchRule entitiesHaveNoSetters = noMethods()
            .that()
            .arePublic()
            .and()
            .areDeclaredInClassesThat(annotatedWith(Entity.class).or(annotatedWith(MappedSuperclass.class)))
            .should()
            .haveNameMatching("set[A-Z].*")
            .as("Entidade não tem setter público. Crie um método com o nome da mudança, como `changeTarget()`, "
                    + "que altera junto tudo o que precisa mudar junto.");

    @ArchTest
    static final ArchRule requestsDeclareWhatIsRequired = methods()
            .that()
            .areDeclaredInClassesThat()
            .resideInAPackage(HTTP)
            .should(new RequiredOrNullableComponents())
            .as("Cada componente do record recebido em `@RequestBody` diz se é obrigatório. "
                    + "Obrigatório leva `@NotNull`, `@NotBlank`, `@NotEmpty` ou uma restrição nossa que inclua "
                    + "uma delas. Opcional leva `@Nullable`. As outras restrições, como `@Size`, aceitam nulo.");

    @ArchTest
    static final ArchRule servicesReturnNoEntities = noMethods()
            .that()
            .arePublic()
            .and()
            .areDeclaredInClassesThat()
            .resideInAPackage(SERVICE)
            .should(ArchCondition.from(describe(
                    "devolver tipo de `domain`",
                    method -> method.getReturnType().getAllInvolvedRawTypes().stream()
                            .anyMatch(resideInAPackage(DOMAIN)))))
            .as("Método público de `service` não devolve tipo de `domain`, nem dentro de `List` ou `Optional`. "
                    + "Converta para um record de `service.dto`.");
}
