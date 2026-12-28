package io.github.gabriell915.shortlink.service.exception;

import java.io.Serial;

/** Falha que o caso de uso previu. O texto chega a quem chamou a API, então não leva detalhe interno. */
public abstract class ApplicationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Reason reason;
    private final String publicMessage;

    protected ApplicationException(Reason reason, String publicMessage) {
        super(publicMessage);
        this.reason = reason;
        this.publicMessage = publicMessage;
    }

    public Reason reason() {
        return reason;
    }

    public String publicMessage() {
        return publicMessage;
    }

    public enum Reason {
        NOT_FOUND,
        EXPIRED,
        UNAVAILABLE
    }
}
