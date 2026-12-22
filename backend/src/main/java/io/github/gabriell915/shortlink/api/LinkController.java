package io.github.gabriell915.shortlink.api;

import io.github.gabriell915.shortlink.service.LinkService;
import io.github.gabriell915.shortlink.service.dto.LinkDto;
import io.github.gabriell915.shortlink.service.dto.LinkPageDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import java.net.URI;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LinkController {

    private static final int LAST_PAGE = Integer.MAX_VALUE / LinkService.PAGE_SIZE;

    private final LinkService service;

    public LinkController(LinkService service) {
        this.service = service;
    }

    @PostMapping("/api/links")
    public ResponseEntity<LinkDto> create(@Valid @RequestBody CreateLinkRequest request) {
        LinkDto link = service.create(request.url(), request.expiresAt());
        return ResponseEntity.created(URI.create("/r/" + link.code())).body(link);
    }

    @GetMapping("/api/links")
    public LinkPageDto list(@RequestParam(defaultValue = "0") @PositiveOrZero @Max(LAST_PAGE) int page) {
        return service.list(page);
    }

    @GetMapping("/r/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        return redirectTo(service.open(code));
    }

    @RequestMapping(path = "/r/{code}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> preview(@PathVariable String code) {
        return redirectTo(service.preview(code));
    }

    private static ResponseEntity<Void> redirectTo(String url) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(url))
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
