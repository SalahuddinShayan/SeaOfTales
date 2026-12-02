package com.seaoftales.content.dto;

import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;

import java.time.Instant;

public final class AdminNovelDtos {
    private AdminNovelDtos() {}

    public record NovelDetails(
            Long id,
            String title,
            String authorUsername,
            Language sourceLanguage,
            String description,
            String coverUrl,
            NovelStatus status,
            Instant createdAt,
            Instant updatedAt) {}

    public record AuthorOption(String username, boolean enabled) {}
}
