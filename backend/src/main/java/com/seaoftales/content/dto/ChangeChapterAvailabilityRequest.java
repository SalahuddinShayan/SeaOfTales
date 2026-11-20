package com.seaoftales.content.dto;
import com.seaoftales.content.enums.ChapterAccessState;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
public record ChangeChapterAvailabilityRequest(@NotNull Boolean temporarilyUnavailable,
                                                @NotNull Instant expectedUpdatedAt,
                                                ChapterAccessState expectedAccessState,
                                                String reason) { }
