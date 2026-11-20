package com.seaoftales.content.service;

import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import com.seaoftales.identity.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Internal, admin-authorized recovery operation. No public HTTP route is registered for retrying jobs.
 * Recovery preserves the committed entitlement cursor and lifetime attempt count.
 */
@Service
public class ChapterPriceReconciliationRecoveryService {
    private final ChapterPriceReconciliationRepository jobs;
    private final UserRepository users;

    public ChapterPriceReconciliationRecoveryService(ChapterPriceReconciliationRepository jobs, UserRepository users) {
        this.jobs = jobs;
        this.users = users;
    }

    @Transactional
    public void requeueFailedJob(Long jobId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())
                || users.findByUsername(authentication.getName())
                    .filter(user -> user.getRole() == com.seaoftales.identity.enums.UserRole.ADMIN).isEmpty()) {
            throw new AccessDeniedException("An authenticated administrator is required to recover reconciliation work.");
        }
        var job = jobs.findByIdForUpdate(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Reconciliation job not found."));
        job.requeue();
        jobs.saveAndFlush(job);
    }
}
