package io.github.gabriell915.shortlink.api;

import io.github.gabriell915.shortlink.service.LinkService;
import io.github.gabriell915.shortlink.service.dto.LinkDto;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LinkController {

    private final LinkService service;

    public LinkController(LinkService service) {
        this.service = service;
    }

    @PostMapping("/api/links")
    public ResponseEntity<LinkDto> create(@Valid @RequestBody CreateLinkRequest request) {
        LinkDto link = service.create(request.url());
        return ResponseEntity.created(URI.create("/r/" + link.code())).body(link);
    }

    @GetMapping("/r/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        LinkDto link = service.find(code);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(link.url()))
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
