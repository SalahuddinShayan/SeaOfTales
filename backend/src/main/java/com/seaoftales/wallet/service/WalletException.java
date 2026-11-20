package com.seaoftales.wallet.service;

import org.springframework.http.HttpStatus;

public class WalletException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public WalletException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }

    public static WalletException badRequest(String message) {
        return new WalletException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    public static WalletException notFound() {
        return new WalletException(HttpStatus.NOT_FOUND, "not_found", "Wallet account was not found.");
    }

    public static WalletException insufficientFunds() {
        return new WalletException(HttpStatus.CONFLICT, "insufficient_balance", "The wallet balance is insufficient.");
    }

    public static WalletException idempotencyConflict() {
        return new WalletException(HttpStatus.CONFLICT, "idempotency_conflict",
                "The idempotency key was already used for a different wallet operation.");
    }
}
