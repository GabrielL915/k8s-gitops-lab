package io.github.gabriell915.shortlink.architecture;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.lang.ArchRule;

final class ArchitectureRules {

    private final String api;
    private final String service;
    private final String domain;

    ArchitectureRules(Class<?> application) {
        String root = application.getPackageName();
        api = root + ".api..";
        service = root + ".service..";
        domain = root + ".domain..";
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
}
