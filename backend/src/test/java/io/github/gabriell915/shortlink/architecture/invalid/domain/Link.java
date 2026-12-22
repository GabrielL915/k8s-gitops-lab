package io.github.gabriell915.shortlink.architecture.invalid.domain;

import io.github.gabriell915.shortlink.architecture.invalid.service.dto.LinkDto;
import jakarta.persistence.Entity;

@Entity
public class Link extends BaseEntity {

    private String url;

    public Link(String url) {
        this.url = url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public LinkDto toDto() {
        return new LinkDto(url);
    }
}
