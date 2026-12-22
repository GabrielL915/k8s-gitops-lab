package io.github.gabriell915.shortlink.architecture.invalid.api;

public abstract class CrudController<E, D> {

    protected abstract D toDto(E entity);
}
