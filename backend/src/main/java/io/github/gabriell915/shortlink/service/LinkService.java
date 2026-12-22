package io.github.gabriell915.shortlink.service;

import io.github.gabriell915.shortlink.domain.Link;
import io.github.gabriell915.shortlink.domain.LinkRepository;
import io.github.gabriell915.shortlink.service.dto.LinkDto;
import io.github.gabriell915.shortlink.service.dto.LinkPageDto;
import io.github.gabriell915.shortlink.service.exception.LinkExpiredException;
import io.github.gabriell915.shortlink.service.exception.LinkNotFoundException;
import io.github.gabriell915.shortlink.service.exception.NoFreeCodeException;
import java.time.Clock;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkService {

    public static final int PAGE_SIZE = 20;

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
    public LinkDto create(String url, @Nullable Instant expiresAt) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            Link link = new Link(codes.next(), url, clock.instant(), expiresAt);
            int inserted = links.insertIfCodeIsFree(
                    link.getCode(), link.getTargetUrl(), link.getCreatedAt(), link.getExpiresAt());
            if (inserted == 1) {
                return toDto(link);
            }
        }
        throw new NoFreeCodeException();
    }

    @Transactional(readOnly = true)
    public LinkPageDto list(int page) {
        Slice<Link> slice = links.findAllByOrderByIdDesc(PageRequest.of(page, PAGE_SIZE));
        return new LinkPageDto(slice.map(LinkService::toDto).getContent(), slice.hasNext());
    }

    @Transactional
    public String open(String code) {
        return links.countClick(code, clock.instant())
                .orElseThrow(() -> links.existsByCode(code) ? new LinkExpiredException() : new LinkNotFoundException());
    }

    @Transactional(readOnly = true)
    public String preview(String code) {
        Link link = links.findByCode(code).orElseThrow(LinkNotFoundException::new);
        if (link.isExpiredAt(clock.instant())) {
            throw new LinkExpiredException();
        }
        return link.getTargetUrl();
    }

    private static LinkDto toDto(Link link) {
        return new LinkDto(
                link.getCode(), link.getTargetUrl(), link.getCreatedAt(), link.getExpiresAt(), link.getClickCount());
    }
}
