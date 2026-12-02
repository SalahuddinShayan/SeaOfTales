package com.seaoftales.identity.service;

import com.seaoftales.identity.dto.AdminInvitationHistoryDtos;
import com.seaoftales.identity.entity.Invitation;
import com.seaoftales.identity.repository.InvitationRepository;
import com.seaoftales.identity.repository.PendingRegistrationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminInvitationHistoryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort INVITATION_ORDER = Sort.by(
            Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final InvitationRepository invitations;
    private final PendingRegistrationRepository pendingRegistrations;

    public AdminInvitationHistoryService(InvitationRepository invitations,
                                         PendingRegistrationRepository pendingRegistrations) {
        this.invitations = invitations;
        this.pendingRegistrations = pendingRegistrations;
    }

    @Transactional(readOnly = true)
    public AdminInvitationHistoryDtos.PageResponse<AdminInvitationHistoryDtos.InvitationSummary> list(
            int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }
        Page<Invitation> result = invitations.findAll(PageRequest.of(page, size, INVITATION_ORDER));
        Set<Long> startedInvitationIds = result.getContent().isEmpty()
                ? Set.of()
                : pendingRegistrations.findAllByInvitationIdInAndConsumedFalse(
                                result.getContent().stream().map(Invitation::getId).toList())
                        .stream().map(registration -> registration.getInvitationId())
                        .collect(Collectors.toSet());
        Instant now = Instant.now();
        var content = result.getContent().stream()
                .map(invitation -> summary(invitation, startedInvitationIds, now))
                .toList();
        return new AdminInvitationHistoryDtos.PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private AdminInvitationHistoryDtos.InvitationSummary summary(
            Invitation invitation, Set<Long> startedInvitationIds, Instant now) {
        AdminInvitationHistoryDtos.Status status = invitation.isUsed()
                ? AdminInvitationHistoryDtos.Status.USED
                : !invitation.getExpiresAt().isAfter(now)
                ? AdminInvitationHistoryDtos.Status.EXPIRED
                : AdminInvitationHistoryDtos.Status.AVAILABLE_PENDING;
        return new AdminInvitationHistoryDtos.InvitationSummary(
                invitation.getId(), invitation.getRecipientEmail(), invitation.getType(),
                invitation.getPreferredLanguage(), invitation.getCreatedAt(), invitation.getExpiresAt(),
                invitation.getUsedAt(), status, startedInvitationIds.contains(invitation.getId()));
    }
}
