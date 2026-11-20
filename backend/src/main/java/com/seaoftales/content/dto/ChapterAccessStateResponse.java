package com.seaoftales.content.dto;

import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;

import java.time.Instant;

public record ChapterAccessStateResponse(
        Long id,
        Long novelId,
        String chapterNumber,
        ChapterState editorialState,
        ChapterAccessState accessState,
        Instant updatedAt,
        boolean temporarilyUnavailable,
        String unavailabilityReason) {
    public ChapterAccessStateResponse(Long id,Long novelId,String chapterNumber,ChapterState editorialState,
                                      ChapterAccessState accessState,Instant updatedAt) {
        this(id,novelId,chapterNumber,editorialState,accessState,updatedAt,false,null);
    }
}
