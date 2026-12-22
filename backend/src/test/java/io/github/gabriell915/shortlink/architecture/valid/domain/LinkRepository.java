package io.github.gabriell915.shortlink.architecture.valid.domain;

public interface LinkRepository {

    Link findByCode(String code);
}
