package io.github.gabriell915.shortlink.architecture.valid.service;

import io.github.gabriell915.shortlink.architecture.valid.domain.Link;
import io.github.gabriell915.shortlink.architecture.valid.domain.LinkRepository;
import io.github.gabriell915.shortlink.architecture.valid.service.dto.LinkDto;

public class LinkService {

    private final LinkRepository repository;

    public LinkService(LinkRepository repository) {
        this.repository = repository;
    }

    public LinkDto create(String url) {
        return toDto(new Link("abc1234", url));
    }

    public LinkDto find(String code) {
        return toDto(repository.findByCode(code));
    }

    private static LinkDto toDto(Link link) {
        return new LinkDto(link.code(), link.url());
    }
}
