package io.github.gabriell915.shortlink.api;

import jakarta.validation.constraints.Future;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record CreateLinkRequest(
        @HttpUrl String url,

        @Nullable @Future(message = "Informe uma data no futuro.")
        Instant expiresAt) {}
