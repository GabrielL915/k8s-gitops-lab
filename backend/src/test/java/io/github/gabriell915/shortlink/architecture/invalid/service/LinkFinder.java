package io.github.gabriell915.shortlink.architecture.invalid.service;

import io.github.gabriell915.shortlink.architecture.invalid.domain.Link;

public class LinkFinder {

    public Link find(String url) {
        return new Link(url);
    }
}
