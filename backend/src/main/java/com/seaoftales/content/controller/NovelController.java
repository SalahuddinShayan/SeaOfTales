package com.seaoftales.content.controller;

import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.service.NovelService;
import com.seaoftales.content.service.PublicNovelService;
import com.seaoftales.content.service.PublicChapterReaderService;
import com.seaoftales.content.service.ChapterAccessPolicy;
import com.seaoftales.identity.repository.UserRepository;
import org.springframework.security.core.Authentication;

import java.io.IOException;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/novels")
public class NovelController {

    private final NovelService novelService;
    private final PublicNovelService publicNovelService;
    private final PublicChapterReaderService publicChapterReaderService;
    private final ChapterAccessPolicy chapterAccessPolicy;
    private final UserRepository users;

    public NovelController(NovelService novelService, PublicNovelService publicNovelService, PublicChapterReaderService publicChapterReaderService,
                           ChapterAccessPolicy chapterAccessPolicy, UserRepository users) {
        this.novelService = novelService;
        this.publicNovelService = publicNovelService;
        this.publicChapterReaderService = publicChapterReaderService;
        this.chapterAccessPolicy = chapterAccessPolicy;
        this.users = users;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Novel> createNovel(
        @RequestParam String title,
        @RequestParam String authorUsername,
        @RequestParam Language sourceLanguage,
        @RequestParam(required = false) String description,
        @RequestParam NovelStatus status,
        @RequestPart(required = false) MultipartFile coverImage
) throws IOException {

    Novel novel = new Novel();

    novel.setTitle(title);
    novel.setAuthorUsername(authorUsername);
    novel.setSourceLanguage(sourceLanguage);
    novel.setDescription(description);
    novel.setStatus(status);

    Novel createdNovel = novelService.createNovel(novel, coverImage);

    return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(createdNovel);
}

    @GetMapping
    public ResponseEntity<List<Novel>> getAllNovels() {
        return ResponseEntity.ok(novelService.getAllNovels());
    }

    @GetMapping("/{novelId}/public")
    public ResponseEntity<?> getPublicNovel(@PathVariable Long novelId) {
        try {
            return ResponseEntity.ok(publicNovelService.getNovel(novelId));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{novelId}/chapters/{chapterId}/public")
    public ResponseEntity<?> getPublicChapter(@PathVariable Long novelId, @PathVariable Long chapterId, Authentication authentication) {
        try {
            Long userId = authenticatedUserId(authentication);
            var resolution = chapterAccessPolicy.resolve(novelId, chapterId, userId,
                    authenticatedUsername(authentication));
            if (resolution.reader() != null) return ResponseEntity.ok(resolution.reader());
            return ResponseEntity.status(switch (resolution.outcome()) {
                case "AUTHENTICATION_REQUIRED" -> HttpStatus.UNAUTHORIZED;
                case "PURCHASE_REQUIRED" -> HttpStatus.PAYMENT_REQUIRED;
                case "TEMPORARILY_UNAVAILABLE", "UNSUPPORTED_ACCESS_MODE" -> HttpStatus.CONFLICT;
                default -> HttpStatus.NOT_FOUND;
            }).body(resolution);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{novelId}/chapters/{chapterId}/access")
    public ResponseEntity<?> resolveChapterAccess(@PathVariable Long novelId, @PathVariable Long chapterId, Authentication authentication) {
        Long userId = authenticatedUserId(authentication);
        String username = authenticatedUsername(authentication);
        var resolution = chapterAccessPolicy.resolve(novelId, chapterId, userId, username);
        if (resolution.outcome().equals("NOT_FOUND")) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(resolution);
    }

    private Long authenticatedUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) return null;
        return users.findByUsername(authentication.getName()).map(user -> user.getId()).orElse(null);
    }

    private String authenticatedUsername(Authentication authentication) {
        return authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())
                ? null : authentication.getName();
    }

    @GetMapping("/{novelId}/cover")
    public ResponseEntity<Resource> getCoverImage(@PathVariable Long novelId) {
        try {
            Resource image = novelService.getCoverImage(novelId);
            MediaType mediaType = MediaTypeFactory.getMediaType(image)
                    .orElse(MediaType.APPLICATION_OCTET_STREAM);
            return ResponseEntity.ok().contentType(mediaType).body(image);
        } catch (NoSuchElementException | IllegalArgumentException exception) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> getNovelOptions() {
        Map<String, Object> options = new LinkedHashMap<>();

        options.put("sourceLanguages", Language.values());
        options.put("statuses", NovelStatus.values());

        return ResponseEntity.ok(options);
    }
}
