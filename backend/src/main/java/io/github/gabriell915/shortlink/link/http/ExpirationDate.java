package io.github.gabriell915.shortlink.link.http;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Future;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Future
@ReportAsSingleViolation
@Constraint(validatedBy = ExpirationDateValidator.class)
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ExpirationDate {

    String message() default "Informe uma data no futuro, até o ano 9999.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
