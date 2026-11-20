package com.seaoftales.wallet.service;

import com.seaoftales.wallet.controller.WalletController;
import com.seaoftales.wallet.dto.WalletDtos;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.ResponseEntity;

@RestControllerAdvice(basePackageClasses = WalletController.class)
public class WalletApiExceptionHandler {
    @ExceptionHandler(WalletException.class)
    public ResponseEntity<WalletDtos.Error> walletError(WalletException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new WalletDtos.Error(exception.getCode(), exception.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<WalletDtos.Error> invalidRequest(Exception exception) {
        return ResponseEntity.badRequest().body(
                new WalletDtos.Error("invalid_request", "The request is malformed or contains invalid values."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<WalletDtos.Error> integrityConflict(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new WalletDtos.Error("wallet_conflict", "The wallet operation could not be applied."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<WalletDtos.Error> unexpected(Exception exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new WalletDtos.Error("internal_error", "The wallet request could not be completed."));
    }
}
