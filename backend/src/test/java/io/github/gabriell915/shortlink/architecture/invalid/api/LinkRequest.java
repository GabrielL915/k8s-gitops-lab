package io.github.gabriell915.shortlink.architecture.invalid.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record LinkRequest(
        @Size(max = 2048) String url, @NotNull List<LinkTag> tags) {}
