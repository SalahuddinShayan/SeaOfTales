package com.seaoftales.identity.controller;

import com.seaoftales.identity.dto.PublicProfileResponse;
import com.seaoftales.identity.dto.ProfileActivityComment;
import com.seaoftales.identity.dto.ProfileActivityPage;
import com.seaoftales.identity.dto.ProfileActivityReaction;
import com.seaoftales.identity.service.PublicProfileActivityService;
import com.seaoftales.identity.service.PublicProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import com.seaoftales.storage.ImageStorageService;
import com.seaoftales.storage.ImageUploadPolicy;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/profiles")
public class PublicProfileController {
    private final PublicProfileService profiles; private final PublicProfileActivityService activity; private final ImageStorageService storage;

    public PublicProfileController(PublicProfileService profiles, PublicProfileActivityService activity, ImageStorageService storage) { this.profiles = profiles; this.activity = activity; this.storage = storage; }

    @GetMapping("/{username}")
    public ResponseEntity<PublicProfileResponse> get(@PathVariable String username) {
        try { return ResponseEntity.ok(profiles.getProfile(username)); }
        catch (IllegalArgumentException exception) { return ResponseEntity.notFound().build(); }
    }

    @GetMapping("/{username}/picture")
    public ResponseEntity<Resource> picture(@PathVariable String username) {
        try { Resource image = profiles.getPicture(username, storage); return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noCache()).contentType(MediaTypeFactory.getMediaType(image).orElse(MediaType.APPLICATION_OCTET_STREAM)).body(image); }
        catch (IllegalArgumentException exception) { return ResponseEntity.notFound().build(); }
    }

    @GetMapping("/{username}/activity/comments")
    public ResponseEntity<ProfileActivityPage<ProfileActivityComment>> comments(
            @PathVariable String username, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (!validPage(page, size)) return ResponseEntity.badRequest().build();
        try { return ResponseEntity.ok(activity.comments(username, page, size)); }
        catch (IllegalArgumentException exception) { return ResponseEntity.notFound().build(); }
    }

    @GetMapping("/{username}/activity/reactions")
    public ResponseEntity<ProfileActivityPage<ProfileActivityReaction>> reactions(
            @PathVariable String username, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (!validPage(page, size)) return ResponseEntity.badRequest().build();
        try { return ResponseEntity.ok(activity.reactions(username, page, size)); }
        catch (IllegalArgumentException exception) { return ResponseEntity.notFound().build(); }
    }

    private boolean validPage(int page, int size) { return page >= 0 && size >= 1 && size <= 50; }

    @PatchMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> update(@RequestPart(value = "profilePicture", required = false) MultipartFile file,
                                    Authentication authentication) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Choose a non-empty profile picture."));
        }
        ImageUploadPolicy policy = ImageUploadPolicy.PROFILE_PICTURE;
        if (file.getSize() > policy.maxBytes()) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("message", "Profile pictures must be 1 MB or smaller."));
        }

        final String replacement;
        try {
            replacement = storage.store(file, policy);
        } catch (IllegalArgumentException invalidImage) {
            return ResponseEntity.badRequest().body(Map.of("message", safeImageError(invalidImage)));
        } catch (IOException storageFailure) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Profile picture could not be saved. Please try again."));
        }

        final String previous;
        try {
            previous = profiles.updateReaderPicture(authentication.getName(), replacement);
        } catch (AccessDeniedException forbidden) {
            deleteQuietly(replacement);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only Reader accounts can update a profile picture."));
        } catch (IllegalArgumentException missingProfile) {
            deleteQuietly(replacement);
            return ResponseEntity.notFound().build();
        } catch (RuntimeException persistenceFailure) {
            deleteQuietly(replacement);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Profile picture could not be updated. Your current picture was kept."));
        }

        if (previous != null && !previous.equals(replacement)) {
            try {
                if (!profiles.isPictureReferenced(previous)) storage.delete(previous);
            } catch (RuntimeException ignored) {
                // Keep the successful profile update; orphan cleanup can be retried separately.
            }
        }
        return ResponseEntity.ok(profiles.getProfile(authentication.getName()));
    }

    private void deleteQuietly(String reference) {
        try { storage.delete(reference); } catch (RuntimeException ignored) { }
    }

    private String safeImageError(IllegalArgumentException exception) {
        String message = exception.getMessage();
        if (message != null && message.contains("dimensions")) return "Profile picture dimensions are too large.";
        if (message != null && message.contains("size")) return "Profile pictures must be 1 MB or smaller.";
        return "Choose a valid JPEG, PNG, or GIF image. Animated GIFs are not supported.";
    }
}
