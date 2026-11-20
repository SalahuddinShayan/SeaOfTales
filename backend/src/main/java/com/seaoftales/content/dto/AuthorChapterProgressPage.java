package com.seaoftales.content.dto;

import java.util.List;

public record AuthorChapterProgressPage(
        List<AuthorChapterProgress> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
