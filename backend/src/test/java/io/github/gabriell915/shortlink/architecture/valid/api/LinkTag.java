package io.github.gabriell915.shortlink.architecture.valid.api;

import jakarta.validation.constraints.NotBlank;

public record LinkTag(@NotBlank String name) {}
