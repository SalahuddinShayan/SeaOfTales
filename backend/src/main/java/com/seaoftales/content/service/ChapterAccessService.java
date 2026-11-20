package com.seaoftales.content.service;

import com.seaoftales.content.dto.ChapterAccessStateResponse;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
public class ChapterAccessService {
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;
    private final ChapterPriceReconciliationRepository reconciliations;

    public ChapterAccessService(ChapterRepository chapters, ChapterEditionRepository editions, ChapterPriceReconciliationRepository reconciliations) {
        this.chapters = chapters;
        this.editions = editions;
        this.reconciliations = reconciliations;
    }

    @Transactional
    public ChapterAccessStateResponse setTemporarilyUnavailable(Long chapterId, boolean unavailable, String reason,
                                                                 ChapterAccessState expectedAccessState, Instant expectedUpdatedAt) {
        if (chapterId == null || chapterId < 1 || expectedUpdatedAt == null) throw new IllegalArgumentException("Chapter and expected update time are required.");
        if (reason != null && reason.length() > 500) throw new IllegalArgumentException("The availability reason cannot exceed 500 characters.");
        Chapter chapter = chapters.findByIdForUpdate(chapterId).orElseThrow(() -> new IllegalArgumentException("Chapter not found."));
        if (!Objects.equals(chapter.getAccessState(), expectedAccessState) || !Objects.equals(chapter.getUpdatedAt(), expectedUpdatedAt))
            throw new ChapterAccessConflictException("Chapter changed since it was loaded. Refresh and try again.");
        ChapterEdition edition = editions.findByChapterId(chapterId).orElse(null);
        if (chapter.getState() != ChapterState.EDITED || !isComplete(edition) || chapter.getAccessState() == null)
            throw new ChapterAccessConflictException("Only a complete chapter with a recorded access state can change availability.");
        if (!unavailable && reconciliations.existsUnresolvedByChapterId(chapterId))
            throw new ChapterAccessConflictException("Chapter price reconciliation must finish before restoration.");
        chapter.setTemporarilyUnavailable(unavailable);
        chapter.setUnavailabilityReason(unavailable && reason != null && !reason.isBlank() ? reason.trim() : null);
        return toResponse(chapters.saveAndFlush(chapter));
    }

    @Transactional
    public ChapterAccessStateResponse changeAccessState(Long chapterId, ChapterAccessState accessState,
                                                        ChapterAccessState expectedAccessState, Instant expectedUpdatedAt) {
        if (chapterId == null || chapterId < 1) {
            throw new IllegalArgumentException("Invalid chapter ID.");
        }
        if (accessState == null || expectedUpdatedAt == null) {
            throw new IllegalArgumentException("Access state and expected update time are required.");
        }

        Chapter chapter = chapters.findByIdForUpdate(chapterId)
                .orElseThrow(() -> new IllegalArgumentException("Chapter not found."));
        if (!Objects.equals(chapter.getAccessState(), expectedAccessState)
                || !Objects.equals(chapter.getUpdatedAt(), expectedUpdatedAt)) {
            throw new ChapterAccessConflictException("Chapter changed since it was loaded. Refresh and try again.");
        }

        ChapterEdition edition = editions.findByChapterId(chapterId).orElse(null);
        if (chapter.getState() != ChapterState.EDITED || !isComplete(edition)) {
            throw new ChapterAccessConflictException("Only a chapter with a complete edited edition can change access state.");
        }
        if (accessState == ChapterAccessState.RELEASED
                && reconciliations.existsUnresolvedByChapterId(chapterId)) {
            throw new ChapterAccessConflictException("Chapter price reconciliation must finish before publication.");
        }

        chapter.setAccessState(accessState);
        Chapter saved = chapters.saveAndFlush(chapter);
        return toResponse(saved);
    }

    private boolean isComplete(ChapterEdition edition) {
        if (edition == null || ChapterPricing.isWhitespaceOnly(edition.getTitle())) return false;
        try { ChapterPricing.characterCount(edition.getContent()); return true; }
        catch (IllegalArgumentException invalid) { return false; }
    }

    private ChapterAccessStateResponse toResponse(Chapter chapter) {
        return new ChapterAccessStateResponse(chapter.getId(), chapter.getNovelId(),
                chapter.getChapterNumber(), chapter.getState(), chapter.getAccessState(), chapter.getUpdatedAt(),
                chapter.isTemporarilyUnavailable(), chapter.getUnavailabilityReason());
    }
}
