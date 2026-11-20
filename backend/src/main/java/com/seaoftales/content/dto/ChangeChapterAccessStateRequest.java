package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterAccessState;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record ChangeChapterAccessStateRequest(
        @NotNull ChapterAccessState accessState,
        ChapterAccessState expectedAccessState,
        @NotNull Instant expectedUpdatedAt) {
}
