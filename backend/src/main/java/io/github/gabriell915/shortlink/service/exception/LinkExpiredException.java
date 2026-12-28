package io.github.gabriell915.shortlink.service.exception;

import java.io.Serial;

public class LinkExpiredException extends ApplicationException {

    @Serial
    private static final long serialVersionUID = 1L;

    public LinkExpiredException() {
        super(Reason.EXPIRED, "Link expirado.");
    }
}
