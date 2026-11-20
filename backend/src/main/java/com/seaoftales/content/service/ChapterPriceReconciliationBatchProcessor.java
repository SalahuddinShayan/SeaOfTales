package com.seaoftales.content.service;

import com.seaoftales.content.entity.ChapterEntitlement;
import com.seaoftales.content.entity.ChapterPriceAdjustment;
import com.seaoftales.content.entity.ChapterPriceReconciliation;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPriceAdjustmentRepository;
import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.service.WalletOperationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** One bounded, all-or-nothing reconciliation batch. */
@Service
public class ChapterPriceReconciliationBatchProcessor {
    private static final int BATCH_SIZE = 25;
    private final ChapterPriceReconciliationRepository jobs;
    private final ChapterEntitlementRepository entitlements;
    private final ChapterPriceAdjustmentRepository adjustments;
    private final WalletOperationService wallet;

    public ChapterPriceReconciliationBatchProcessor(ChapterPriceReconciliationRepository jobs,
                                                      ChapterEntitlementRepository entitlements,
                                                      ChapterPriceAdjustmentRepository adjustments,
                                                      WalletOperationService wallet) {
        this.jobs = jobs;
        this.entitlements = entitlements;
        this.adjustments = adjustments;
        this.wallet = wallet;
    }

    @Transactional
    public void processNext(ChapterPriceReconciliationAttempt attempt) {
        List<ChapterPriceReconciliation> pending = jobs.lockNextPending(Instant.now(), PageRequest.of(0, 1));
        if (pending.isEmpty()) return;
        ChapterPriceReconciliation job = pending.getFirst();
        try {
            // This caller-owned snapshot survives even if the transaction proxy throws during commit,
            // after this method body has returned and its ordinary catch block can no longer run.
            attempt.selected(job.getId(), job.getLastEntitlementId(), job.getAttemptCount());
            job.beginAttempt();
            process(job);
        } catch (RuntimeException failure) {
            // Throwing out of this proxied method forces rollback before the orchestrator records failure.
            throw new ChapterPriceReconciliationBatchException(job.getId(), failure);
        }
    }

    private void process(ChapterPriceReconciliation job) {
        List<ChapterEntitlement> rows = entitlements.findByChapterIdAndIdGreaterThanOrderByIdAsc(
                job.getChapterId(), job.getLastEntitlementId(), PageRequest.of(0, BATCH_SIZE));
        if (rows.isEmpty()) {
            job.complete();
            jobs.saveAndFlush(job);
            return;
        }
        for (ChapterEntitlement entitlement : rows) {
            if (job.getEditionVersion() > entitlement.getReconciledEditionVersion()) {
                long priorFloor = entitlement.getReconciledPrice();
                long credit = Math.max(0L, priorFloor - job.getNewPrice());
                long resultingFloor = Math.min(priorFloor, job.getNewPrice());
                if (credit > 0) {
                    String key = "chapter-price-adjustment:" + entitlement.getId() + ":" + job.getEditionVersion();
                    var receipt = wallet.chapterPriceDecreaseCredit(entitlement.getBuyerUserId(), credit, key);
                    adjustments.saveAndFlush(new ChapterPriceAdjustment(entitlement.getId(), entitlement.getPurchaseId(),
                            entitlement.getChapterId(), entitlement.getReconciledEditionId(), job.getEditionId(),
                            entitlement.getReconciledEditionVersion(), job.getEditionVersion(), entitlement.getReconciledVersion(),
                            job.getContentHash(), priorFloor, job.getNewPrice(), credit, CurrencyId.PLATFORM_CREDIT,
                            receipt.ledgerEntryId(), key));
                }
                entitlement.reconcile(resultingFloor, job.getEditionId(), job.getEditionVersion(), job.getContentHash(), credit);
            }
            job.advance(entitlement.getId());
        }
        entitlements.flush();
        jobs.saveAndFlush(job);
    }
}
