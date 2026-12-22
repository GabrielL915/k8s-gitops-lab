package io.github.gabriell915.shortlink.architecture.invalid.domain;

import io.github.gabriell915.shortlink.architecture.invalid.service.dto.LinkDto;

public record Link(String url) {

    public LinkDto toDto() {
        return new LinkDto(url);
    }
}
