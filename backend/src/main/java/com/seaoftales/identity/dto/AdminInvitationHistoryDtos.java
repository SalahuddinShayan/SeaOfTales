package com.seaoftales.identity.dto;

import com.seaoftales.content.enums.Language;
import com.seaoftales.identity.enums.InvitationType;

import java.time.Instant;
import java.util.List;

public final class AdminInvitationHistoryDtos {
    private AdminInvitationHistoryDtos() {}

    public enum Status { USED, EXPIRED, AVAILABLE_PENDING }

    public record InvitationSummary(
            Long id,
            String recipientEmail,
            InvitationType type,
            Language preferredLanguage,
            Instant createdAt,
            Instant expiresAt,
            Instant usedAt,
            Status status,
            boolean registrationStarted) {}

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages) {}
}
