package io.github.natanimn.telebof.exceptions;

/** The request may have been applied before the connection failed. */
public class IndeterminateRequestException extends TimeoutException {
    public IndeterminateRequestException(String message) {
        super(message);
    }
}
