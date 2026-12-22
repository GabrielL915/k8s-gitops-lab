package io.github.gabriell915.shortlink.service.dto;

import java.time.Instant;

public record LinkDto(String code, String url, Instant createdAt) {}
