package com.seaoftales.content.service;

import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

/** Commits failure metadata in a fresh transaction after the batch processor has rolled back. */
@Service
public class ChapterPriceReconciliationFailureRecorder {
    private final ChapterPriceReconciliationRepository jobs;
    private final int maxAttempts;
    private final long baseDelayMillis;

    public ChapterPriceReconciliationFailureRecorder(ChapterPriceReconciliationRepository jobs,
            @Value("${seaoftales.chapter-price-reconciliation.max-attempts:3}") int maxAttempts,
            @Value("${seaoftales.chapter-price-reconciliation.base-delay-ms:10000}") long baseDelayMillis) {
        this.jobs = jobs;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.baseDelayMillis = Math.max(0, baseDelayMillis);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean recordFailureIfUnchanged(Long jobId, Long expectedCursor, int expectedAttemptCount,
                                            String safeDescription) {
        var job = jobs.findByIdForUpdate(jobId).orElse(null);
        // Re-read under the job lock after the batch transaction ended. A commit exception can have an
        // uncertain outcome; never attach a stale failure to a job another worker already advanced.
        if (job == null || !"PENDING".equals(job.getStatus())
                || !Objects.equals(job.getLastEntitlementId(), expectedCursor)
                || job.getAttemptCount() != expectedAttemptCount) return false;
        job.recordFailure(Instant.now(), safeDescription, maxAttempts, baseDelayMillis);
        jobs.saveAndFlush(job);
        return true;
    }

    public static String describe(Throwable failure) {
        if (failure == null) return "UnknownFailure";
        String simpleName = failure.getClass().getSimpleName().replaceAll("[^A-Za-z0-9_$]", "");
        String message = failure.getMessage() == null ? "" : failure.getMessage();
        message = message.replaceAll("[\\r\\n\\t]+", " ")
                .replaceAll("(?i)(password|secret|token|authorization|api[_-]?key|credential|jdbc[_-]?url)\\s*[:=]\\s*[^ ,;]+", "$1=[redacted]")
                .replaceAll("(?i)jdbc:[^\\s,;]+", "[redacted-jdbc-url]")
                .replaceAll("(?i)bearer\\s+[^\\s,;]+", "Bearer [redacted]")
                .replaceAll("[\\p{Cntrl}]", " ").trim();
        String result = message.isEmpty() ? simpleName : simpleName + ": " + message;
        return result.length() <= 500 ? result : result.substring(0, 500);
    }
}
