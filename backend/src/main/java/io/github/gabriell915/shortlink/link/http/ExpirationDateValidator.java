package io.github.gabriell915.shortlink.link.http;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public class ExpirationDateValidator implements ConstraintValidator<ExpirationDate, Instant> {

    private static final Instant YEAR_10000 = Instant.parse("+10000-01-01T00:00:00Z");

    @Override
    public boolean isValid(@Nullable Instant value, ConstraintValidatorContext context) {
        return value == null || value.isBefore(YEAR_10000);
    }
}
