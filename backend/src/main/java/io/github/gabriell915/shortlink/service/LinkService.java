package io.github.gabriell915.shortlink.service;

import io.github.gabriell915.shortlink.domain.Link;
import io.github.gabriell915.shortlink.domain.LinkRepository;
import io.github.gabriell915.shortlink.service.dto.LinkDto;
import io.github.gabriell915.shortlink.service.exception.LinkNotFoundException;
import io.github.gabriell915.shortlink.service.exception.NoFreeCodeException;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkService {

    private static final int MAX_ATTEMPTS = 5;

    private final LinkRepository links;
    private final CodeGenerator codes;
    private final Clock clock;

    public LinkService(LinkRepository links, CodeGenerator codes, Clock clock) {
        this.links = links;
        this.codes = codes;
        this.clock = clock;
    }

    @Transactional
    public LinkDto create(String url) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            Link link = new Link(codes.next(), url, clock.instant());
            if (links.insertIfCodeIsFree(link.getCode(), link.getTargetUrl(), link.getCreatedAt()) == 1) {
                return toDto(link);
            }
        }
        throw new NoFreeCodeException();
    }

    public LinkDto find(String code) {
        return links.findByCode(code).map(LinkService::toDto).orElseThrow(LinkNotFoundException::new);
    }

    private static LinkDto toDto(Link link) {
        return new LinkDto(link.getCode(), link.getTargetUrl(), link.getCreatedAt());
    }
}
