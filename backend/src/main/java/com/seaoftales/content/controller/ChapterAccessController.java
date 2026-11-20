package com.seaoftales.content.controller;

import com.seaoftales.content.dto.ChangeChapterAccessStateRequest;
import com.seaoftales.content.dto.ChangeChapterAvailabilityRequest;
import com.seaoftales.content.service.ChapterAccessConflictException;
import com.seaoftales.content.service.ChapterAccessService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/editor/chapters")
public class ChapterAccessController {
    private final ChapterAccessService access;

    public ChapterAccessController(ChapterAccessService access) {
        this.access = access;
    }

    @PatchMapping("/{chapterId}/access-state")
    public ResponseEntity<?> changeAccessState(@PathVariable Long chapterId,
                                               @Valid @RequestBody ChangeChapterAccessStateRequest request) {
        if (chapterId < 1) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid chapter ID."));
        }
        try {
            return ResponseEntity.ok(access.changeAccessState(chapterId, request.accessState(),
                    request.expectedAccessState(), request.expectedUpdatedAt()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (ChapterAccessConflictException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
        }
    }

    @PatchMapping("/{chapterId}/availability")
    public ResponseEntity<?> changeAvailability(@PathVariable Long chapterId,
                                                @Valid @RequestBody ChangeChapterAvailabilityRequest request) {
        try {
            return ResponseEntity.ok(access.setTemporarilyUnavailable(chapterId, request.temporarilyUnavailable(),
                    request.reason(), request.expectedAccessState(), request.expectedUpdatedAt()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
        } catch (ChapterAccessConflictException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
        }
    }
}
