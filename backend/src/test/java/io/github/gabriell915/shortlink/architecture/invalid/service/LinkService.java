package io.github.gabriell915.shortlink.architecture.invalid.service;

import io.github.gabriell915.shortlink.architecture.invalid.api.LinkRequest;
import io.github.gabriell915.shortlink.architecture.invalid.service.dto.LinkDto;
import org.springframework.beans.factory.annotation.Value;

public class LinkService {

    @Value("${shortlink.base-url}")
    protected String baseUrl;

    public LinkDto create(LinkRequest request) {
        return new LinkDto(baseUrl + request.url());
    }
}
