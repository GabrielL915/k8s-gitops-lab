package io.github.gabriell915.shortlink.architecture.invalid.api;

import io.github.gabriell915.shortlink.architecture.invalid.domain.Link;
import io.github.gabriell915.shortlink.architecture.invalid.service.dto.LinkDto;

public class LinkController extends CrudController<Link, LinkDto> {

    @Override
    protected LinkDto toDto(Link link) {
        return link.toDto();
    }
}
