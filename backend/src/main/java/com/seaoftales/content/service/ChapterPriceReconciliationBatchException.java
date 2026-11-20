package com.seaoftales.content.service;

/** Carries the selected durable job identifier across the rollback boundary. */
public final class ChapterPriceReconciliationBatchException extends RuntimeException {
    private final Long jobId;

    public ChapterPriceReconciliationBatchException(Long jobId, Throwable cause) {
        super("Reconciliation batch failed for job " + jobId, cause);
        this.jobId = jobId;
    }

    public Long jobId() { return jobId; }
}
