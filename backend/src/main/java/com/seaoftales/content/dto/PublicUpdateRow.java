package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterAccessState;
import java.time.Instant;

public record PublicUpdateRow(Long chapterId, Long novelId, String novelTitle, String coverImage,
                             String chapterNumber, String chapterTitle, Instant updatedAt,
                             ChapterAccessState accessState) { }
