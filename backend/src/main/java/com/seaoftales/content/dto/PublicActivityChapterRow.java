package com.seaoftales.content.dto;

public record PublicActivityChapterRow(Long chapterId, Long novelId, String novelTitle,
                                       String chapterNumber, String chapterTitle, String content) { }
