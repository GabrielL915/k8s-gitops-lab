package io.github.gabriell915.shortlink.architecture.invalid.service;

import io.github.gabriell915.shortlink.architecture.invalid.api.LinkRequest;
import io.github.gabriell915.shortlink.architecture.invalid.service.dto.LinkDto;

public class LinkService {

    public LinkDto create(LinkRequest request) {
        return new LinkDto(request.url());
    }
}
