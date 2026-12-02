package com.seaoftales.content.controller;

import com.seaoftales.content.dto.AuthorChapterSubmissionRequest;
import com.seaoftales.content.service.DuplicateChapterException;
import jakarta.validation.Valid;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.seaoftales.content.service.AuthorPortalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/author")
public class AuthorPortalController {
    private final AuthorPortalService portal;

    public AuthorPortalController(AuthorPortalService portal) {
        this.portal = portal;
    }

    @GetMapping("/novels")
    public ResponseEntity<?> novels(Authentication authentication) {
        try {
            return ResponseEntity.ok(portal.novelsForAuthor(authentication.getName()));
        } catch (org.springframework.security.access.AccessDeniedException exception) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("code", "author_required"));
        }
    }

    @GetMapping("/novels/{novelId}/chapters")
    public ResponseEntity<?> chapters(
            @PathVariable Long novelId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        if (page < 0 || size < 1 || size > 50) {
            return ResponseEntity.badRequest().body(Map.of("code", "invalid_pagination"));
        }
        try {
            return ResponseEntity.ok(portal.chaptersForNovel(authentication.getName(), novelId, page, size));
        } catch (org.springframework.security.access.AccessDeniedException exception) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("code", "author_required"));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/novels/{novelId}/chapters")
    public ResponseEntity<?> submitChapter(
            @PathVariable Long novelId,
            @Valid @RequestBody AuthorChapterSubmissionRequest request,
            Authentication authentication) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(portal.submitChapter(authentication.getName(), novelId, request));
        } catch (org.springframework.security.access.AccessDeniedException exception) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("code", "author_required"));
        } catch (DuplicateChapterException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code", "duplicate_chapter"));
        } catch (IllegalArgumentException exception) {
            if ("Novel not found.".equals(exception.getMessage())) return ResponseEntity.notFound().build();
            return ResponseEntity.badRequest().body(Map.of("code", "invalid_submission", "message", exception.getMessage()));
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> invalidSubmission(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldErrors().stream()
                .findFirst().orElse(null);
        if (fieldError == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "code", "invalid_submission", "message", "The chapter submission is invalid."));
        }
        return ResponseEntity.badRequest().body(Map.of(
                "code", "invalid_submission",
                "field", fieldError.getField(),
                "reason", validationReason(fieldError),
                "message", fieldError.getDefaultMessage() == null
                        ? "The chapter submission is invalid."
                        : fieldError.getDefaultMessage()));
    }

    private String validationReason(FieldError error) {
        return switch (error.getCode() == null ? "" : error.getCode()) {
            case "NotBlank", "NotNull" -> "required";
            case "Size" -> "too_long";
            case "Pattern" -> "format";
            default -> "invalid";
        };
    }
}
