package io.github.gabriell915.shortlink.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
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

import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import org.springframework.beans.factory.annotation.Autowired;

final class ArchitectureRules {

    private final Class<?> application;
    private final String api;
    private final String service;
    private final String domain;
    private final String dto;

    ArchitectureRules(Class<?> application) {
        this.application = application;
        String root = application.getPackageName();
        api = root + ".api..";
        service = root + ".service..";
        domain = root + ".domain..";
        dto = root + ".service.dto..";
    }

    ArchRule layersPointInward() {
        return layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("api")
                .definedBy(api)
                .layer("service")
                .definedBy(service)
                .layer("domain")
                .definedBy(domain)
                .whereLayer("api")
                .mayOnlyAccessLayers("service")
                .whereLayer("service")
                .mayOnlyAccessLayers("domain")
                .whereLayer("domain")
                .mayNotAccessAnyLayer()
                .as("`api` só usa `service`, `service` só usa `domain`, e `domain` não usa nenhuma das duas. "
                        + "Se o controller precisa de um dado, crie um caso de uso em `service` "
                        + "que devolva um record de `service.dto`.");
    }

    ArchRule classesLiveInALayer() {
        return classes()
                .should()
                .resideInAnyPackage(api, service, domain)
                .orShould()
                .be(application)
                .as("Classe fica em `api` (HTTP), `service` (casos de uso) ou `domain` (entidades e repositórios). "
                        + "No pacote raiz fica só a classe da aplicação.");
    }

    ArchRule dependenciesArriveByConstructor() {
        return CompositeArchRule.of(NO_CLASSES_SHOULD_USE_FIELD_INJECTION)
                .and(noMethods().should().beAnnotatedWith(Autowired.class))
                .as("Sem injeção em campo nem em setter. Receba a dependência pelo construtor e guarde em um campo "
                        + "`private final`. `@Value` vai no parâmetro do construtor.");
    }

    ArchRule dtosAreRecords() {
        return classes()
                .that()
                .resideInAPackage(dto)
                .should()
                .beRecords()
                .as("DTO é `record`: imutável e sem setter. Outro tipo de classe não fica em `service.dto`. "
                        + "Caso de uso e mapper ficam em `service`, exceção fica em `service.exception`.");
    }

    ArchRule exceptionTextStaysInside() {
        return noClasses()
                .that()
                .resideInAPackage(api)
                .should()
                .accessTargetWhere(target(owner(assignableTo(Throwable.class)))
                        .and(target(nameMatching("getMessage|getLocalizedMessage|toString"))))
                .as("O texto da exceção não vai para o cliente, porque pode expor SQL e nomes internos. "
                        + "O handler em `api` devolve um `ProblemDetail` com texto escrito para quem chama. "
                        + "Para registrar a falha, passe a exceção inteira ao logger.");
    }

    ArchRule entitiesHaveNoSetters() {
        return noMethods()
                .that()
                .arePublic()
                .and()
                .areDeclaredInClassesThat(annotatedWith(Entity.class).or(annotatedWith(MappedSuperclass.class)))
                .should()
                .haveNameMatching("set[A-Z].*")
                .as("Entidade não tem setter público. Crie um método com o nome da mudança, como `changeTarget()`, "
                        + "que altera junto tudo o que precisa mudar junto.");
    }

    ArchRule requestsDeclareWhatIsRequired() {
        return methods()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage(api)
                .should(new RequiredOrNullableComponents())
                .as("Cada componente do record recebido em `@RequestBody` diz se é obrigatório. "
                        + "Obrigatório leva `@NotNull`, `@NotBlank`, `@NotEmpty` ou uma restrição nossa que inclua "
                        + "uma delas. Opcional leva `@Nullable`. As outras restrições, como `@Size`, aceitam nulo.");
    }

    ArchRule servicesReturnNoEntities() {
        return noMethods()
                .that()
                .arePublic()
                .and()
                .areDeclaredInClassesThat()
                .resideInAPackage(service)
                .should(ArchCondition.from(describe(
                        "devolver tipo de `domain`",
                        method -> method.getReturnType().getAllInvolvedRawTypes().stream()
                                .anyMatch(resideInAPackage(domain)))))
                .as("Método público de `service` não devolve tipo de `domain`, nem dentro de `List` ou `Optional`. "
                        + "Converta para um record de `service.dto`.");
    }
}
