package io.github.gabriell915.shortlink.architecture.invalid.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class LinkExceptionHandler {

    public ProblemDetail handle(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }
}
