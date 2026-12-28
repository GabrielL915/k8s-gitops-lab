package io.github.gabriell915.shortlink.link.service.exception;

import io.github.gabriell915.shortlink.shared.error.ApplicationException;
import java.io.Serial;

public class NoFreeCodeException extends ApplicationException {

    @Serial
    private static final long serialVersionUID = 1L;

    public NoFreeCodeException() {
        super(Reason.UNAVAILABLE, "Não foi possível gerar um código para o link. Tente de novo em instantes.");
    }
}
