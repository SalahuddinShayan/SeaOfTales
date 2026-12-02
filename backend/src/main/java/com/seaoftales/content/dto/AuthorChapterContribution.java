package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterState;

import java.time.Instant;

public record AuthorChapterContribution(Long chapterId, Long novelId, String novelTitle,
                                        String chapterNumber, String originalTitle,
                                        ChapterState workflowState, Instant submittedAt,
                                        Instant updatedAt) { }
