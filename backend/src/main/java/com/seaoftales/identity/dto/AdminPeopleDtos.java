package com.seaoftales.identity.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.seaoftales.content.dto.AuthorChapterContribution;
import com.seaoftales.content.dto.AuthorNovelSummary;
import com.seaoftales.content.enums.Language;
import com.seaoftales.identity.enums.UserRole;

import java.time.Instant;
import java.util.List;

public final class AdminPeopleDtos {
    private AdminPeopleDtos() { }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) { }

    public record UserSummary(Long id, String username, String email, UserRole role, boolean enabled,
                              Language preferredLanguage, Instant createdAt, Instant lastLogin) { }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record UserDetails(Long id, String username, String email, UserRole role, boolean enabled,
                              Language preferredLanguage, Instant createdAt, Instant updatedAt,
                              Instant lastLogin, AuthorDetails authorDetails) { }

    public record AuthorDetails(List<AuthorNovelSummary> assignedNovels,
                                PageResponse<AuthorChapterContribution> contributions) { }
}
