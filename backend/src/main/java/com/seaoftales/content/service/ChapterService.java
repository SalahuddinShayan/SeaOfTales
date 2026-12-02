package com.seaoftales.content.service;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterSource;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.ChapterOrigin;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.NovelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.hibernate.exception.ConstraintViolationException;

import java.math.BigInteger;
import java.util.List;

@Service
public class ChapterService {

    private final ChapterRepository chapterRepository;
    private final ChapterSourceRepository chapterSourceRepository;
    private final NovelRepository novelRepository;

    public ChapterService(
            ChapterRepository chapterRepository,
            ChapterSourceRepository chapterSourceRepository,
            NovelRepository novelRepository) {
        this.chapterRepository = chapterRepository;
        this.chapterSourceRepository = chapterSourceRepository;
        this.novelRepository = novelRepository;
    }

    @Transactional
    public ChapterSource createChapterSource(
            Long novelId,
            String chapterNumber,
            String title,
            String content) {

        return createChapterSource(novelId, chapterNumber, title, content, null, ChapterOrigin.LEGACY_UNKNOWN);
    }

    @Transactional
    public ChapterSource createChapterSource(
            Long novelId,
            String chapterNumber,
            String title,
            String content,
            String translationInstructions) {

        return createChapterSource(novelId, chapterNumber, title, content, translationInstructions,
                ChapterOrigin.LEGACY_UNKNOWN);
    }

    @Transactional
    public ChapterSource createChapterSource(
            Long novelId,
            String chapterNumber,
            String title,
            String content,
            String translationInstructions,
            ChapterOrigin origin) {

        if (novelId == null || !novelRepository.existsById(novelId)) {
            throw new IllegalArgumentException("Novel not found.");
        }
        if (chapterNumber == null || chapterNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("챕터 번호를 입력해 주세요.");
        }
        String submittedChapterNumber = chapterNumber.trim();
        if (submittedChapterNumber.length() > 100) {
            throw new IllegalArgumentException("챕터 번호는 100자 이하여야 합니다.");
        }
        if (!submittedChapterNumber.matches("0*[1-9][0-9]*")) {
            throw new IllegalArgumentException("챕터 번호는 1 이상의 정수여야 합니다.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Chapter title is required.");
        }
        if (title.trim().length() > 255) {
            throw new IllegalArgumentException("Chapter title must be 255 characters or fewer.");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Source content is required.");
        }
        if (content.length() > 100_000) {
            throw new IllegalArgumentException("Original chapter content must be 100,000 characters or fewer.");
        }
        if (translationInstructions != null && translationInstructions.length() > 4000) {
            throw new IllegalArgumentException("Translation instructions must be 4,000 characters or fewer.");
        }

        String normalizedChapterNumber = new BigInteger(submittedChapterNumber).toString();
        if (chapterRepository.existsByNovelIdAndChapterNumber(novelId, normalizedChapterNumber)) {
            throw new DuplicateChapterException("Chapter already exists for this novel.");
        }

        Chapter chapter = new Chapter();
        chapter.setNovelId(novelId);
        chapter.setChapterNumber(normalizedChapterNumber);
        chapter.setState(ChapterState.UPLOADED);
        Chapter savedChapter;
        try {
            savedChapter = chapterRepository.saveAndFlush(chapter);
        } catch (DataIntegrityViolationException exception) {
            if (isNovelChapterNumberConflict(exception)) {
                throw new DuplicateChapterException("Chapter already exists for this novel.", exception);
            }
            throw exception;
        }

        ChapterSource chapterSource = new ChapterSource();
        chapterSource.setChapterId(savedChapter.getId());
        chapterSource.setOrigin(origin == null ? ChapterOrigin.LEGACY_UNKNOWN : origin);
        chapterSource.setTitle(title.trim());
        chapterSource.setContent(content);
        chapterSource.setTranslationInstructions(translationInstructions == null || translationInstructions.isBlank()
                ? null : translationInstructions.strip());
        return chapterSourceRepository.save(chapterSource);
    }

    private boolean isNovelChapterNumberConflict(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException constraintViolation
                    && constraintViolation.getConstraintName() != null
                    && constraintViolation.getConstraintName().toLowerCase(java.util.Locale.ROOT)
                    .contains("uk_chapters_novel_number")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public List<Chapter> getByNovel(Long novelId) {
        return chapterRepository.findByNovelIdOrderByChapterNumberAsc(novelId);
    }

    public Chapter getById(Long chapterId) {
        return chapterRepository.findById(chapterId)
                .orElseThrow(() -> new IllegalArgumentException("Chapter not found."));
    }

    public ChapterSource getSource(Long chapterId) {
        return chapterSourceRepository.findByChapterId(chapterId)
                .orElseThrow(() -> new IllegalStateException("Chapter source not found."));
    }
}
