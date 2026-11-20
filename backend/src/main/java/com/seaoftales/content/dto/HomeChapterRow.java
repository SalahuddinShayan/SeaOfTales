package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import java.time.Instant;

public record HomeChapterRow(
        Long id,
        Long novelId,
        String chapterNumber,
        String title,
        Instant updatedAt,
        ChapterState state,
        ChapterAccessState accessState,
        String content) {
}
