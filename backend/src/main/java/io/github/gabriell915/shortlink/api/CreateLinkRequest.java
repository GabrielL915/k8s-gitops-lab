package io.github.gabriell915.shortlink.api;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record CreateLinkRequest(
        @HttpUrl String url, @Nullable @ExpirationDate Instant expiresAt) {}
