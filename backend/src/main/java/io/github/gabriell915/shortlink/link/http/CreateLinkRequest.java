package io.github.gabriell915.shortlink.link.http;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.jspecify.annotations.Nullable;

public record CreateLinkRequest(
        @HttpUrl String url, @Nullable @ExpirationDate Instant expiresAt) {

    public CreateLinkRequest {
        expiresAt = expiresAt == null ? null : expiresAt.truncatedTo(ChronoUnit.MICROS);
    }
}
