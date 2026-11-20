package com.seaoftales.content;

import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPriceAdjustmentRepository;
import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterPriceReconciliationWorker;
import com.seaoftales.content.service.ChapterPriceReconciliationFailureRecorder;
import com.seaoftales.content.service.TranslationProcessingService;
import com.seaoftales.content.service.ChapterPurchaseService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import com.seaoftales.wallet.service.WalletOperationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/** Fails during Spring's transaction commit phase after the batch target method has returned. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reconciliation_commit_failure;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "seaoftales.chapter-price-reconciliation.max-attempts=3",
        "seaoftales.chapter-price-reconciliation.base-delay-ms=0",
        "seaoftales.chapter-price-reconciliation.schedule-delay=PT1H"
})
class ChapterPriceReconciliationCommitFailureTest {
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private ChapterEntitlementRepository entitlements;
    @Autowired private ChapterPriceReconciliationRepository jobs;
    @Autowired private ChapterPriceAdjustmentRepository adjustments;
    @Autowired private ChapterPurchaseService purchaseService;
    @Autowired private TranslationProcessingService translation;
    @Autowired private ChapterPriceReconciliationWorker worker;
    @Autowired private ChapterPriceReconciliationFailureRecorder failures;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private JdbcTemplate jdbc;

    @MockitoSpyBean private WalletOperationService walletOperations;

    @Test
    void commitPhaseFailureRollsBackAndRetryResumesWithoutDuplicateCredit() {
        User admin = user(UserRole.ADMIN, "commit-admin");
        User buyer = user(UserRole.READER, "commit-buyer");
        credits.credit(buyer.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                20, "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, "Reconciliation test wallet"));

        Chapter chapter = chapter("commit-failure");
        purchaseService.purchase(buyer.getUsername(), chapter.getId(), "purchase-" + UUID.randomUUID());
        ChapterEntitlement entitlementBefore = entitlements.findByBuyerUserIdAndChapterId(buyer.getId(), chapter.getId())
                .orElseThrow();
        ChapterEdition updated = translation.saveEdition(chapter.getId(), "Updated chapter", "x".repeat(8_000));
        ChapterPriceReconciliation job = jobs.findAll().stream()
                .filter(row -> row.getChapterId().equals(chapter.getId())
                        && row.getEditionVersion() == updated.getContentVersion())
                .findFirst().orElseThrow();

        AtomicBoolean failCommit = new AtomicBoolean(true);
        doAnswer(invocation -> {
            Object receipt = invocation.callRealMethod();
            if (failCommit.compareAndSet(true, false)) {
                assertTrue(TransactionSynchronizationManager.isSynchronizationActive());
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void beforeCommit(boolean readOnly) {
                        throw new IllegalStateException("simulated Spring commit-phase failure");
                    }
                });
            }
            return receipt;
        }).when(walletOperations).chapterPriceDecreaseCredit(any(), any(long.class), any());

        // The processor method returns normally. Spring's transaction proxy then invokes beforeCommit;
        // its exception rolls back the database transaction and is caught by the worker's outer boundary.
        worker.processBatch();
        assertFalse(failCommit.get(), "the deterministic failure was injected in the commit phase");

        ChapterPriceReconciliation afterCommitFailure = jobs.findById(job.getId()).orElseThrow();
        assertEquals("PENDING", afterCommitFailure.getStatus());
        assertEquals(1, afterCommitFailure.getAttemptCount());
        assertEquals(1, afterCommitFailure.getCycleAttemptCount());
        assertNotNull(afterCommitFailure.getLastFailureAt());
        assertTrue(afterCommitFailure.getLastError().contains("commit-phase failure"));
        assertEquals(job.getLastEntitlementId(), afterCommitFailure.getLastEntitlementId());
        assertEquals(7L, balance(buyer));
        assertEquals(0L, chapterPriceCreditCount(buyer));
        assertEquals(0, adjustmentCount(chapter));
        ChapterEntitlement entitlementAfterRollback = entitlements
                .findByBuyerUserIdAndChapterId(buyer.getId(), chapter.getId()).orElseThrow();
        assertEquals(entitlementBefore.getReconciledEditionVersion(), entitlementAfterRollback.getReconciledEditionVersion());
        assertEquals(entitlementBefore.getReconciledPrice(), entitlementAfterRollback.getReconciledPrice());

        // The next invocation sees the unchanged cursor, performs the credit once, and a final empty
        // batch completes the job without repeating that credit.
        worker.processBatch();
        ChapterPriceReconciliation afterRetry = jobs.findById(job.getId()).orElseThrow();
        assertEquals("PENDING", afterRetry.getStatus());
        assertTrue(afterRetry.getLastEntitlementId() > 0);
        assertEquals(2, afterRetry.getAttemptCount());
        assertEquals(10L, balance(buyer));
        assertEquals(1L, chapterPriceCreditCount(buyer));
        assertEquals(1, adjustmentCount(chapter));
        assertFalse(failures.recordFailureIfUnchanged(job.getId(), job.getLastEntitlementId(),
                job.getAttemptCount(), "stale commit failure"),
                "an old snapshot cannot record failure against an advanced job");
        assertEquals(2, jobs.findById(job.getId()).orElseThrow().getAttemptCount());

        worker.processBatch();
        assertEquals("COMPLETED", jobs.findById(job.getId()).orElseThrow().getStatus());
        assertEquals(3, jobs.findById(job.getId()).orElseThrow().getAttemptCount());
        assertEquals(10L, balance(buyer));
        assertEquals(1L, chapterPriceCreditCount(buyer));
        assertEquals(1, adjustmentCount(chapter));
    }

    private Chapter chapter(String label) {
        Novel novel = new Novel();
        novel.setAuthorUsername(label);
        novel.setTitle(label);
        novel.setSourceLanguage(Language.ENGLISH);
        novel.setStatus(NovelStatus.ONGOING);
        novel = novels.saveAndFlush(novel);

        Chapter chapter = new Chapter();
        chapter.setNovelId(novel.getId());
        chapter.setChapterNumber("1");
        chapter.setState(ChapterState.EDITED);
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL);
        chapter = chapters.saveAndFlush(chapter);

        ChapterEdition edition = new ChapterEdition();
        edition.setChapterId(chapter.getId());
        edition.setTitle("Chapter " + label);
        edition.setContent("x".repeat(10_001));
        editions.saveAndFlush(edition);
        return chapter;
    }

    private User user(UserRole role, String prefix) {
        String name = prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        User user = new User();
        user.setUsername(name);
        user.setEmail(name + "@example.test");
        user.setPasswordHash("test-hash");
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    private long balance(User user) {
        return wallets.findByUserIdAndCurrencyId(user.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance();
    }

    private long chapterPriceCreditCount(User user) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wallet_ledger_entries "
                + "WHERE user_id=? AND transaction_type='CHAPTER_PRICE_DECREASE_CREDIT'", Long.class, user.getId());
    }

    private int adjustmentCount(Chapter chapter) {
        return (int) adjustments.findAll().stream().filter(row -> row.getChapterId().equals(chapter.getId())).count();
    }
}
