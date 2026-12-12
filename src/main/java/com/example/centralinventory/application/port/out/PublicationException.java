package com.example.centralinventory.application.port.out;

public class PublicationException extends RuntimeException {

    public enum Reason {
        UNAVAILABLE,
        TIMEOUT,
        INTERNAL
    }

    private final Reason reason;

    public PublicationException(Reason reason, Throwable cause) {
        super(cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
