package io.github.gabriell915.shortlink.architecture.invalid.domain;

import io.github.gabriell915.shortlink.architecture.invalid.api.LinkRequest;

public interface LinkRepository {

    Link save(LinkRequest request);
}
