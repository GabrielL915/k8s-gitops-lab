package io.github.gabriell915.shortlink.link.service.dto;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record LinkDto(
        String code,
        String url,
        Instant createdAt,
        @Nullable Instant expiresAt,
        long clickCount) {}
