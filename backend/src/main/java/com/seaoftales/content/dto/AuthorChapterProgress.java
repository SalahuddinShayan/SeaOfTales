package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;

import java.time.Instant;

public record AuthorChapterProgress(
        Long id,
        Long novelId,
        String chapterNumber,
        String originalTitle,
        ChapterState editorialState,
        ChapterAccessState accessState,
        Boolean temporarilyUnavailable,
        Instant submittedAt,
        Instant updatedAt) {
}
