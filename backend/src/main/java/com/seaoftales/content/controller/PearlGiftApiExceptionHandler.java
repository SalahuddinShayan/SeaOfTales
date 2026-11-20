package com.seaoftales.content.controller;

import com.seaoftales.content.dto.PearlGiftDtos;
import com.seaoftales.content.service.PearlGiftException;
import com.seaoftales.wallet.service.WalletException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = PearlGiftController.class)
public class PearlGiftApiExceptionHandler {
    @ExceptionHandler(PearlGiftException.class)
    public ResponseEntity<PearlGiftDtos.Error> giftError(PearlGiftException exception) {
        return ResponseEntity.status(exception.status())
                .body(new PearlGiftDtos.Error(exception.code(), exception.getMessage()));
    }

    @ExceptionHandler(WalletException.class)
    public ResponseEntity<PearlGiftDtos.Error> walletError(WalletException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new PearlGiftDtos.Error(exception.getCode(), exception.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class, MissingRequestHeaderException.class})
    public ResponseEntity<PearlGiftDtos.Error> invalidRequest(Exception exception) {
        return ResponseEntity.badRequest()
                .body(new PearlGiftDtos.Error("invalid_request", "The gift request is malformed or invalid."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<PearlGiftDtos.Error> integrityConflict(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new PearlGiftDtos.Error("gift_conflict", "The gift could not be recorded."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<PearlGiftDtos.Error> unexpected(Exception exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new PearlGiftDtos.Error("internal_error", "The gift could not be completed."));
    }
}
