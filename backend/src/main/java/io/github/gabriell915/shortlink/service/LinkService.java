package io.github.gabriell915.shortlink.service;

import io.github.gabriell915.shortlink.domain.Link;
import io.github.gabriell915.shortlink.domain.LinkRepository;
import io.github.gabriell915.shortlink.service.dto.LinkDto;
import io.github.gabriell915.shortlink.service.exception.LinkNotFoundException;
import java.time.Clock;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class LinkService {

    private static final String UNIQUE_CODE_CONSTRAINT = "link_code_key";
    private static final int MAX_ATTEMPTS = 5;

    private final LinkRepository links;
    private final CodeGenerator codes;
    private final Clock clock;

    public LinkService(LinkRepository links, CodeGenerator codes, Clock clock) {
        this.links = links;
        this.codes = codes;
        this.clock = clock;
    }

    public LinkDto create(String url) {
        for (int attempt = 1; ; attempt++) {
            try {
                return toDto(links.save(new Link(codes.next(), url, clock.instant())));
            } catch (DataIntegrityViolationException exception) {
                if (attempt == MAX_ATTEMPTS || !isCodeCollision(exception)) {
                    throw exception;
                }
            }
        }
    }

    public LinkDto find(String code) {
        return links.findByCode(code).map(LinkService::toDto).orElseThrow(LinkNotFoundException::new);
    }

    private static boolean isCodeCollision(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException violation
                && UNIQUE_CODE_CONSTRAINT.equals(violation.getConstraintName());
    }

    private static LinkDto toDto(Link link) {
        return new LinkDto(link.getCode(), link.getTargetUrl(), link.getCreatedAt());
    }
}
