package com.seaoftales.content.dto;

import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;

import java.time.Instant;

public record AuthorNovelSummary(
        Long id,
        String title,
        Language sourceLanguage,
        NovelStatus status,
        long chapterCount,
        Instant latestChapterActivityAt) {
}
