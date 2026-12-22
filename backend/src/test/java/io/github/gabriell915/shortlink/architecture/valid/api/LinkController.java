package io.github.gabriell915.shortlink.architecture.valid.api;

import io.github.gabriell915.shortlink.architecture.valid.service.LinkService;
import io.github.gabriell915.shortlink.architecture.valid.service.dto.LinkDto;
import org.springframework.web.bind.annotation.RequestBody;

public class LinkController {

    private final LinkService service;

    public LinkController(LinkService service) {
        this.service = service;
    }

    public LinkDto create(@RequestBody LinkRequest request) {
        return service.create(request.url());
    }

    public LinkDto find(String code) {
        return service.find(code);
    }
}
