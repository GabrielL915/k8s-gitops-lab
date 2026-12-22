package io.github.gabriell915.shortlink.architecture.invalid.api;

import io.github.gabriell915.shortlink.architecture.invalid.domain.Link;
import io.github.gabriell915.shortlink.architecture.invalid.service.LinkService;
import io.github.gabriell915.shortlink.architecture.invalid.service.dto.LinkDto;
import jakarta.annotation.Resource;
import org.jspecify.annotations.Nullable;

public class LinkController extends CrudController<Link, LinkDto> {

    @Resource
    protected @Nullable LinkService linkService;

    @Override
    protected LinkDto toDto(Link link) {
        return link.toDto();
    }
}
