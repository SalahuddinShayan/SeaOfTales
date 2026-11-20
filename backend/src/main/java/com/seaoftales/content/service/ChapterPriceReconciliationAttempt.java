package com.seaoftales.content.service;

/** Per-invocation snapshot retained outside the transaction proxy for commit-time failures. */
final class ChapterPriceReconciliationAttempt {
    private Long jobId;
    private Long cursorBefore;
    private int attemptCountBefore;

    void selected(Long jobId, Long cursorBefore, int attemptCountBefore) {
        this.jobId = jobId;
        this.cursorBefore = cursorBefore;
        this.attemptCountBefore = attemptCountBefore;
    }

    boolean hasSelectedJob() { return jobId != null; }
    Long jobId() { return jobId; }
    Long cursorBefore() { return cursorBefore; }
    int attemptCountBefore() { return attemptCountBefore; }
}
