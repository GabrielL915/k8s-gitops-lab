package io.github.gabriell915.shortlink.architecture.valid.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record LinkRequest(
        @NotBlank String code,
        @HttpUrl String url,
        @Nullable String title,
        int days,
        @NotNull List<LinkTag> tags) {}
