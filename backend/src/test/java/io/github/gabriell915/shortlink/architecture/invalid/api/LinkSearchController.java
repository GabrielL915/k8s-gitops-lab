package io.github.gabriell915.shortlink.architecture.invalid.api;

import io.github.gabriell915.shortlink.architecture.invalid.service.LinkService;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;

public class LinkSearchController {

    private @Nullable LinkService service;

    @Autowired
    public void setService(LinkService service) {
        this.service = service;
    }

    public @Nullable LinkService service() {
        return service;
    }
}
