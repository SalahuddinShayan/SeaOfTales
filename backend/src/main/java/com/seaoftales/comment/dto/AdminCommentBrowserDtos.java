package com.seaoftales.comment.dto;

import com.seaoftales.comment.enums.CommentTargetType;

import java.time.Instant;
import java.util.List;

public final class AdminCommentBrowserDtos {
    private AdminCommentBrowserDtos() { }

    public record PageResponse(List<CommentRecord> content, int page, int size,
                               long totalElements, int totalPages) { }

    public record CommentRecord(Long id, String body, String authorUsername,
                                CommentTargetType targetType, Long targetId,
                                String targetTitle, String novelTitle, String chapterNumber,
                                boolean reply, Long parentCommentId, ParentContext parentContext,
                                Instant createdAt, Instant editedAt) { }

    public record ParentContext(Long id, String authorUsername, String body) { }
}
