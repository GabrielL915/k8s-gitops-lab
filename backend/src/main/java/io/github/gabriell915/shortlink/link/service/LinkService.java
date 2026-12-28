package io.github.gabriell915.shortlink.link.service;

import io.github.gabriell915.shortlink.link.domain.Link;
import io.github.gabriell915.shortlink.link.repository.LinkRepository;
import io.github.gabriell915.shortlink.link.service.dto.LinkDto;
import io.github.gabriell915.shortlink.link.service.dto.LinkPageDto;
import io.github.gabriell915.shortlink.link.service.exception.LinkExpiredException;
import io.github.gabriell915.shortlink.link.service.exception.LinkNotFoundException;
import io.github.gabriell915.shortlink.link.service.exception.NoFreeCodeException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkService {

    private static final int PAGE_SIZE = 20;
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
            if (links.insertIfCodeIsFree(link) == 1) {
                return toDto(link);
            }
        }
        throw new NoFreeCodeException();
    }

    @Transactional(readOnly = true)
    public LinkPageDto list(@Nullable Long cursor) {
        long before = cursor == null ? Long.MAX_VALUE : cursor;
        List<Link> found = links.findByIdLessThanOrderByIdDesc(before, Limit.of(PAGE_SIZE + 1));
        List<Link> page = found.stream().limit(PAGE_SIZE).toList();
        Long nextCursor = found.size() > PAGE_SIZE ? page.getLast().getId() : null;
        return new LinkPageDto(page.stream().map(LinkService::toDto).toList(), nextCursor);
    }

    @Transactional
    public String open(String code) {
        Link link = findActive(code);
        links.countClick(code);
        return link.getTargetUrl();
    }

    @Transactional(readOnly = true)
    public String preview(String code) {
        return findActive(code).getTargetUrl();
    }

    private Link findActive(String code) {
        Link link = links.findByCode(code).orElseThrow(LinkNotFoundException::new);
        if (link.isExpiredAt(clock.instant())) {
            throw new LinkExpiredException();
        }
        return link;
    }

    private static LinkDto toDto(Link link) {
        return new LinkDto(
                link.getCode(), link.getTargetUrl(), link.getCreatedAt(), link.getExpiresAt(), link.getClickCount());
    }
}
