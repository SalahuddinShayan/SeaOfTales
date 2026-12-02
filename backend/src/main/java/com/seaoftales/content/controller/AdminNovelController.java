package com.seaoftales.content.controller;

import com.seaoftales.content.dto.AdminNovelDtos;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.service.NovelService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin/novels")
public class AdminNovelController {
    private final NovelService novels;

    public AdminNovelController(NovelService novels) {
        this.novels = novels;
    }

    @GetMapping("/authors")
    public ResponseEntity<?> authors() {
        return ResponseEntity.ok(novels.getAuthorsForAdmin().stream()
                .map(author -> new AdminNovelDtos.AuthorOption(author.getUsername(), author.isEnabled()))
                .toList());
    }

    @GetMapping("/{novelId}")
    public ResponseEntity<?> get(@PathVariable Long novelId) {
        try {
            return ResponseEntity.ok(details(novels.getNovel(novelId)));
        } catch (NoSuchElementException exception) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping(value = "/{novelId}", consumes = "multipart/form-data")
    public ResponseEntity<?> update(@PathVariable Long novelId,
                                    @RequestParam String title,
                                    @RequestParam String authorUsername,
                                    @RequestParam Language sourceLanguage,
                                    @RequestParam(required = false) String description,
                                    @RequestParam NovelStatus status,
                                    @RequestPart(required = false) MultipartFile coverImage) throws IOException {
        try {
            return ResponseEntity.ok(details(novels.updateNovel(novelId, title, authorUsername,
                    sourceLanguage, description, status, coverImage)));
        } catch (NoSuchElementException exception) {
            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }

    private AdminNovelDtos.NovelDetails details(Novel novel) {
        String coverUrl = novel.getCoverImage() == null || novel.getCoverImage().isBlank()
                ? null : "/api/novels/" + novel.getId() + "/cover";
        return new AdminNovelDtos.NovelDetails(novel.getId(), novel.getTitle(), novel.getAuthorUsername(),
                novel.getSourceLanguage(), novel.getDescription(), coverUrl, novel.getStatus(),
                novel.getCreatedAt(), novel.getUpdatedAt());
    }
}
