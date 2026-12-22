package io.github.gabriell915.shortlink.architecture.invalid.service;

import io.github.gabriell915.shortlink.architecture.invalid.domain.Link;
import java.util.List;
import java.util.Optional;

public class LinkLister {

    public Optional<List<Link>> list() {
        return Optional.empty();
    }
}
