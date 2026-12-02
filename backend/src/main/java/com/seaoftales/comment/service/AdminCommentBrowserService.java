package com.seaoftales.comment.service;

import com.seaoftales.comment.dto.AdminCommentBrowserDtos;
import com.seaoftales.comment.entity.Comment;
import com.seaoftales.comment.enums.CommentTargetType;
import com.seaoftales.comment.repository.CommentRepository;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminCommentBrowserService {
    private static final int MAX_PAGE_SIZE = 100;

    private final CommentRepository comments;
    private final UserRepository users;
    private final NovelRepository novels;
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;

    public AdminCommentBrowserService(CommentRepository comments, UserRepository users,
                                      NovelRepository novels, ChapterRepository chapters,
                                      ChapterEditionRepository editions) {
        this.comments = comments;
        this.users = users;
        this.novels = novels;
        this.chapters = chapters;
        this.editions = editions;
    }

    @Transactional(readOnly = true)
    public AdminCommentBrowserDtos.PageResponse list(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw CommentApiException.badRequest("Page must be non-negative and size must be between 1 and 100.");
        }

        Page<Comment> result = comments.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(page, size));
        List<Comment> rows = result.getContent();
        List<Long> chapterIds = rows.stream().filter(row -> row.getTargetType() == CommentTargetType.CHAPTER)
                .map(Comment::getTargetId).distinct().toList();
        List<Chapter> chapterRows = chapterIds.isEmpty() ? List.of() : chapters.findAllById(chapterIds);
        Map<Long, Chapter> chapterById = chapterRows.stream()
                .collect(Collectors.toMap(Chapter::getId, Function.identity()));

        List<Long> novelIds = new ArrayList<>(rows.stream()
                .filter(row -> row.getTargetType() == CommentTargetType.NOVEL)
                .map(Comment::getTargetId).distinct().toList());
        chapterRows.stream().map(Chapter::getNovelId).filter(id -> id != null).distinct().forEach(novelIds::add);
        Map<Long, Novel> novelById = novelIds.isEmpty() ? Map.of() : novels.findAllById(novelIds).stream()
                .collect(Collectors.toMap(Novel::getId, Function.identity()));

        Map<Long, ChapterEdition> editionByChapterId = chapterIds.isEmpty() ? Map.of()
                : editions.findByChapterIdIn(chapterIds).stream().collect(Collectors.groupingBy(
                        ChapterEdition::getChapterId, Collectors.collectingAndThen(Collectors.maxBy(
                                Comparator.comparing(ChapterEdition::getUpdatedAt,
                                                Comparator.nullsFirst(Comparator.naturalOrder()))
                                        .thenComparing(ChapterEdition::getId,
                                                Comparator.nullsFirst(Comparator.naturalOrder()))),
                                optional -> optional.orElse(null))));

        List<Long> parentIds = rows.stream().map(Comment::getParentCommentId).filter(id -> id != null).distinct().toList();
        Map<Long, Comment> parentById = parentIds.isEmpty() ? Map.of() : comments.findAllById(parentIds).stream()
                .collect(Collectors.toMap(Comment::getId, Function.identity()));

        Set<Long> userIds = rows.stream().map(Comment::getAuthorUserId).collect(Collectors.toSet());
        parentById.values().stream().map(Comment::getAuthorUserId).forEach(userIds::add);
        Map<Long, User> userById = userIds.isEmpty() ? Map.of() : users.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<AdminCommentBrowserDtos.CommentRecord> content = rows.stream()
                .map(row -> toRecord(row, chapterById, novelById, editionByChapterId, parentById, userById)).toList();
        return new AdminCommentBrowserDtos.PageResponse(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private AdminCommentBrowserDtos.CommentRecord toRecord(
            Comment row, Map<Long, Chapter> chapterById, Map<Long, Novel> novelById,
            Map<Long, ChapterEdition> editionByChapterId, Map<Long, Comment> parentById,
            Map<Long, User> userById) {
        User author = userById.get(row.getAuthorUserId());
        String targetTitle = null;
        String novelTitle = null;
        String chapterNumber = null;
        if (row.getTargetType() == CommentTargetType.NOVEL) {
            Novel novel = novelById.get(row.getTargetId());
            targetTitle = novel == null ? null : novel.getTitle();
        } else if (row.getTargetType() == CommentTargetType.CHAPTER) {
            Chapter chapter = chapterById.get(row.getTargetId());
            ChapterEdition edition = editionByChapterId.get(row.getTargetId());
            Novel novel = chapter == null ? null : novelById.get(chapter.getNovelId());
            targetTitle = edition == null ? null : edition.getTitle();
            novelTitle = novel == null ? null : novel.getTitle();
            chapterNumber = chapter == null ? null : chapter.getChapterNumber();
        }

        Comment parent = row.getParentCommentId() == null ? null : parentById.get(row.getParentCommentId());
        AdminCommentBrowserDtos.ParentContext parentContext = parent == null ? null
                : new AdminCommentBrowserDtos.ParentContext(parent.getId(),
                        username(userById.get(parent.getAuthorUserId())), parent.getBody());
        return new AdminCommentBrowserDtos.CommentRecord(row.getId(), row.getBody(),
                username(author), row.getTargetType(), row.getTargetId(), targetTitle,
                novelTitle, chapterNumber, row.getParentCommentId() != null,
                row.getParentCommentId(), parentContext, row.getCreatedAt(), row.getEditedAt());
    }

    private String username(User user) { return user == null ? null : user.getUsername(); }
}
