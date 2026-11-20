package com.seaoftales.content.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Orchestrates a transactionally isolated batch and records failures only after that batch rolls back. */
@Service
public class ChapterPriceReconciliationWorker {
    private static final Logger log = LoggerFactory.getLogger(ChapterPriceReconciliationWorker.class);
    private final ChapterPriceReconciliationBatchProcessor processor;
    private final ChapterPriceReconciliationFailureRecorder failures;

    public ChapterPriceReconciliationWorker(ChapterPriceReconciliationBatchProcessor processor,
                                            ChapterPriceReconciliationFailureRecorder failures) {
        this.processor = processor;
        this.failures = failures;
    }

    @Scheduled(fixedDelayString = "${seaoftales.chapter-price-reconciliation.schedule-delay:PT3S}")
    public void processBatch() {
        ChapterPriceReconciliationAttempt attempt = new ChapterPriceReconciliationAttempt();
        try {
            processor.processNext(attempt);
        } catch (ChapterPriceReconciliationBatchException failure) {
            handleFailure(failure, failure.jobId(), attempt);
        } catch (RuntimeException transactionFailure) {
            // A transaction interceptor can throw at commit after processNext's body has returned.
            // At that point the processor's body-level wrapper cannot catch it; use its caller-owned
            // snapshot to reconcile the durable outcome and record failure only if state is unchanged.
            if (!attempt.hasSelectedJob()) {
                log.error("Chapter price reconciliation failed before a job was selected: {}",
                        ChapterPriceReconciliationFailureRecorder.describe(transactionFailure));
                throw transactionFailure;
            }
            handleFailure(transactionFailure, attempt.jobId(), attempt);
        }
    }

    private void handleFailure(RuntimeException failure, Long jobId, ChapterPriceReconciliationAttempt attempt) {
        Throwable processingCause = failure instanceof ChapterPriceReconciliationBatchException batchFailure
                ? batchFailure.getCause() : failure;
        String description = ChapterPriceReconciliationFailureRecorder.describe(processingCause);
        final boolean recorded;
        try {
            recorded = failures.recordFailureIfUnchanged(jobId, attempt.cursorBefore(),
                    attempt.attemptCountBefore(), description);
        } catch (RuntimeException recordingFailure) {
            // Both the batch and recorder transactions have ended before this point. If metadata cannot
            // be committed, the job may remain eligible; do not claim a retry or terminal state was saved.
            if (failure != recordingFailure) failure.addSuppressed(recordingFailure);
            String recordingDescription = ChapterPriceReconciliationFailureRecorder.describe(recordingFailure);
            log.error("Chapter price reconciliation job {} batch processing failed ({}); "
                            + "persisting failure metadata also failed ({}). Durable retry/backoff could not be confirmed; "
                            + "the job may remain eligible for reselection.",
                    jobId, description, recordingDescription);
            throw failure;
        }
        if (!recorded) {
            log.error("Chapter price reconciliation job {} failed ({}), but its durable state changed since this "
                            + "batch snapshot. No stale failure was recorded; the transaction outcome must be treated as uncertain.",
                    jobId, description);
            throw failure;
        }
        log.warn("Chapter price reconciliation job {} batch failed; failure metadata recording completed: {}",
                jobId, description);
    }
}
