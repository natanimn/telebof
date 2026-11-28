package io.github.natanimn.telebof.exceptions;

public class HttpError extends RuntimeException {
    private final int statusCode;

    public HttpError(int statusCode) {
        super("Bot API returned HTTP " + statusCode);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
