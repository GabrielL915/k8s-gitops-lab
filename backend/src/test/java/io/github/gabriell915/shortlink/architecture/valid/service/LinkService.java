package io.github.gabriell915.shortlink.architecture.valid.service;

import io.github.gabriell915.shortlink.architecture.valid.domain.Link;
import io.github.gabriell915.shortlink.architecture.valid.domain.LinkRepository;
import io.github.gabriell915.shortlink.architecture.valid.service.dto.LinkDto;

public class LinkService {

    private final LinkRepository repository;

    public LinkService(LinkRepository repository) {
        this.repository = repository;
    }

    public LinkDto find(String code) {
        Link link = repository.findByCode(code);
        return new LinkDto(link.code(), link.url());
    }
}
