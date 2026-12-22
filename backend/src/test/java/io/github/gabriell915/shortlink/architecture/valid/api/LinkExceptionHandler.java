package io.github.gabriell915.shortlink.architecture.valid.api;

import java.util.Locale;
import java.util.NoSuchElementException;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class LinkExceptionHandler {

    private final MessageSource messages;

    public LinkExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    public ProblemDetail handle(NoSuchElementException exception, Locale locale) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, messages.getMessage("link.not-found", null, locale));
    }
}
