package io.github.gabriell915.shortlink.architecture.invalid.api;

import io.github.gabriell915.shortlink.architecture.invalid.service.LinkService;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class CrudController<E, D> {

    @Autowired
    protected LinkService service;

    protected abstract D toDto(E entity);
}
