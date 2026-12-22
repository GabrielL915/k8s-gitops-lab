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
            int inserted = links.insertIfCodeIsFree(
                    link.getCode(), link.getTargetUrl(), link.getCreatedAt(), link.getExpiresAt());
            if (inserted == 1) {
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
