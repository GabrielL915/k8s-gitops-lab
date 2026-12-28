package io.github.gabriell915.shortlink.link.service.exception;

import io.github.gabriell915.shortlink.shared.error.ApplicationException;
import java.io.Serial;

public class LinkNotFoundException extends ApplicationException {

    @Serial
    private static final long serialVersionUID = 1L;

    public LinkNotFoundException() {
        super(Reason.NOT_FOUND, "Link não encontrado.");
    }
}
