package com.seaoftales.content.service;

/** Indicates that a novel already has a chapter with the requested chapter number. */
public class DuplicateChapterException extends IllegalStateException {
    public DuplicateChapterException(String message) {
        super(message);
    }

    public DuplicateChapterException(String message, Throwable cause) {
        super(message, cause);
    }
}
