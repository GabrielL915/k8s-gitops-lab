package io.github.gabriell915.shortlink.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.RequestBody;

final class RequiredOrNullableComponents extends ArchCondition<JavaMethod> {

    RequiredOrNullableComponents() {
        super("declarar se cada componente da requisição é obrigatório");
    }

    @Override
    public void check(JavaMethod endpoint, ConditionEvents events) {
        Set<JavaClass> records = new LinkedHashSet<>();
        endpoint.getParameters().stream()
                .filter(parameter -> parameter.isAnnotatedWith(RequestBody.class))
                .forEach(parameter -> addRecordsOf(parameter.getType(), records));
        records.stream()
                .flatMap(RequiredOrNullableComponents::components)
                .map(component -> new SimpleConditionEvent(
                        component,
                        isRequiredOrNullable(component),
                        "Component <%s> não diz se é obrigatório".formatted(component.getFullName())))
                .forEach(events::add);
    }

    private static void addRecordsOf(JavaType type, Set<JavaClass> records) {
        type.getAllInvolvedRawTypes().stream()
                .filter(JavaClass::isRecord)
                .filter(records::add)
                .flatMap(RequiredOrNullableComponents::components)
                .forEach(component -> addRecordsOf(component.getType(), records));
    }

    private static Stream<JavaField> components(JavaClass type) {
        return type.getFields().stream().filter(field -> !field.getModifiers().contains(JavaModifier.STATIC));
    }

    private static boolean isRequiredOrNullable(JavaField component) {
        return component.getRawType().isPrimitive()
                || component.isMetaAnnotatedWith(NotNull.class)
                || component.isMetaAnnotatedWith(NotBlank.class)
                || component.isMetaAnnotatedWith(NotEmpty.class)
                || component.reflect().getAnnotatedType().isAnnotationPresent(Nullable.class);
    }
}
