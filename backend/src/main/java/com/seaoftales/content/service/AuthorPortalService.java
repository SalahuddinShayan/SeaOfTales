package com.seaoftales.content.service;

import com.seaoftales.content.dto.AuthorChapterProgress;
import com.seaoftales.content.dto.AuthorChapterProgressPage;
import com.seaoftales.content.dto.AuthorChapterSubmissionRequest;
import com.seaoftales.content.dto.AuthorChapterSubmissionResponse;
import com.seaoftales.content.dto.AuthorNovelSummary;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterSource;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.enums.ChapterOrigin;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthorPortalService {
    private final UserRepository users;
    private final NovelRepository novels;
    private final ChapterRepository chapters;
    private final ChapterService chapterService;

    public AuthorPortalService(
            UserRepository users,
            NovelRepository novels,
            ChapterRepository chapters,
            ChapterService chapterService) {
        this.users = users;
        this.novels = novels;
        this.chapters = chapters;
        this.chapterService = chapterService;
    }

    @Transactional(readOnly = true)
    public List<AuthorNovelSummary> novelsForAuthor(String username) {
        requireAuthor(username);
        return novels.findAuthorNovelSummaries(username);
    }

    @Transactional(readOnly = true)
    public AuthorChapterProgressPage chaptersForNovel(String username, Long novelId, int page, int size) {
        requireAuthor(username);
        requireOwnedNovel(username, novelId);
        Page<AuthorChapterProgress> result = chapters.findAuthorProgressByNovel(
                username, novelId, PageRequest.of(page, size));
        return new AuthorChapterProgressPage(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public AuthorChapterSubmissionResponse submitChapter(
            String username, Long novelId, AuthorChapterSubmissionRequest request) {
        requireAuthor(username);
        requireOwnedNovel(username, novelId);
        if (request == null) throw new IllegalArgumentException("Submission details are required.");

        ChapterSource source = chapterService.createChapterSource(
                novelId, request.chapterNumber(), request.title(), request.content(), request.translationInstructions(),
                ChapterOrigin.AUTHOR_SUBMISSION);
        Chapter chapter = chapters.findById(source.getChapterId())
                .orElseThrow(() -> new IllegalStateException("The submitted chapter could not be loaded."));
        return new AuthorChapterSubmissionResponse(chapter.getId(), novelId, chapter.getChapterNumber(),
                source.getTitle(), chapter.getState(), chapter.getCreatedAt());
    }

    private void requireAuthor(String username) {
        if (username == null || username.isBlank()) throw new AccessDeniedException("Author access is required.");
        var user = users.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Author access is required."));
        if (user.getRole() != UserRole.AUTHOR) throw new AccessDeniedException("Author access is required.");
    }

    private Novel requireOwnedNovel(String username, Long novelId) {
        if (novelId == null) throw new IllegalArgumentException("Novel is required.");
        Novel novel = novels.findById(novelId).orElseThrow(() -> new IllegalArgumentException("Novel not found."));
        if (!novel.getAuthorUsername().equalsIgnoreCase(username)) {
            throw new IllegalArgumentException("Novel not found.");
        }
        return novel;
    }
}
