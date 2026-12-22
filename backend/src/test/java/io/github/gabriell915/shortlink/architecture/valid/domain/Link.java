package io.github.gabriell915.shortlink.architecture.valid.domain;

import jakarta.persistence.Entity;

@Entity
public class Link {

    private final String code;
    private String url;

    public Link(String code, String url) {
        this.code = code;
        this.url = url;
    }

    public String code() {
        return code;
    }

    public String url() {
        return url;
    }

    public void changeTarget(String newUrl) {
        url = newUrl;
    }
}
