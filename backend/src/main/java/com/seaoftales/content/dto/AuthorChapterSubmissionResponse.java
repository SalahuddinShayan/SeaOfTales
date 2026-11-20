package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterState;

import java.time.Instant;

public record AuthorChapterSubmissionResponse(
        Long chapterId,
        Long novelId,
        String chapterNumber,
        String originalTitle,
        ChapterState editorialState,
        Instant submittedAt) {
}
