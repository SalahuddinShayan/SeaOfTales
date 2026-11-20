package com.seaoftales.content.service;

import org.springframework.http.HttpStatus;

public class PearlGiftException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public PearlGiftException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() { return status; }
    public String code() { return code; }

    public static PearlGiftException badRequest(String code, String message) {
        return new PearlGiftException(HttpStatus.BAD_REQUEST, code, message);
    }

    public static PearlGiftException notFound(String code, String message) {
        return new PearlGiftException(HttpStatus.NOT_FOUND, code, message);
    }

    public static PearlGiftException conflict(String code, String message) {
        return new PearlGiftException(HttpStatus.CONFLICT, code, message);
    }
}
