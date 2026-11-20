package com.seaoftales.content;

import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.*;
import com.seaoftales.content.service.*;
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
import jakarta.persistence.EntityManager;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reconciliation_reliability;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "seaoftales.chapter-price-reconciliation.max-attempts=3",
        "seaoftales.chapter-price-reconciliation.base-delay-ms=0",
        "seaoftales.chapter-price-reconciliation.schedule-delay=PT1H"
})
class ChapterPriceReconciliationReliabilityTest {
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private ChapterPurchaseRepository purchases;
    @Autowired private ChapterEntitlementRepository entitlements;
    @Autowired private ChapterPriceReconciliationRepository jobs;
    @Autowired private ChapterPriceAdjustmentRepository adjustments;
    @Autowired private ChapterPurchaseService purchaseService;
    @Autowired private TranslationProcessingService translation;
    @Autowired private ChapterPriceReconciliationWorker worker;
    @Autowired private ChapterPriceReconciliationRecoveryService recovery;
    @Autowired private ChapterAccessService accessService;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;

    @MockitoSpyBean private WalletOperationService walletOperations;
    @MockitoSpyBean private ChapterPriceAdjustmentRepository adjustmentSpy;

    private final AtomicLong failWalletForUser = new AtomicLong(-1);
    private final AtomicLong failAdjustmentForChapter = new AtomicLong(-1);
    private final AtomicInteger failAdjustmentCall = new AtomicInteger(Integer.MAX_VALUE);
    private final AtomicInteger adjustmentCall = new AtomicInteger();

    @Test
    void retriesFailuresWithoutStarvationAndResumesCommittedCursorSafely() {
        installFailureInjection();
        User admin = user(UserRole.ADMIN, "reconcile-admin");

        User failingReader = fundedReader(admin, "failing-reader");
        Chapter failingChapter = purchasedChapter(failingReader, "oldest-failing-job");
        ChapterPriceReconciliation failingJob = queueDecrease(failingChapter, 8_000);
        failWalletForUser.set(failingReader.getId());

        worker.processBatch();
        ChapterPriceReconciliation afterTransient = job(failingJob.getId());
        assertEquals("PENDING", afterTransient.getStatus());
        assertEquals(1, afterTransient.getAttemptCount());
        assertNotNull(afterTransient.getLastFailureAt());
        assertTrue(afterTransient.getLastError().contains("simulated"));
        assertEquals(0L, afterTransient.getLastEntitlementId());
        assertEquals(7L, balance(failingReader));
        assertEquals(0L, ledgerCredits(failingReader));
        assertEquals(0, adjustmentCount(failingChapter));

        worker.processBatch();
        worker.processBatch();
        ChapterPriceReconciliation terminal = job(failingJob.getId());
        assertEquals("FAILED", terminal.getStatus());
        assertEquals(3, terminal.getAttemptCount());
        assertEquals(7L, balance(failingReader));
        assertEquals(0, adjustmentCount(failingChapter));

        Chapter refreshed = chapters.findById(failingChapter.getId()).orElseThrow();
        assertThrows(ChapterAccessConflictException.class,
                () -> accessService.changeAccessState(refreshed.getId(), ChapterAccessState.RELEASED,
                        refreshed.getAccessState(), refreshed.getUpdatedAt()));
        assertThrows(ChapterAccessConflictException.class,
                () -> accessService.setTemporarilyUnavailable(refreshed.getId(), false, null,
                        refreshed.getAccessState(), refreshed.getUpdatedAt()));

        // A later job must proceed while the failed job is excluded from worker selection.
        User laterReader = fundedReader(admin, "later-reader");
        Chapter laterChapter = purchasedChapter(laterReader, "later-valid-job");
        ChapterPriceReconciliation laterJob = queueDecrease(laterChapter, 7_000);
        failWalletForUser.set(-1);
        worker.processBatch();
        worker.processBatch();
        assertEquals("COMPLETED", job(laterJob.getId()).getStatus(), "status=" + job(laterJob.getId()).getStatus()
                + ", attempts=" + job(laterJob.getId()).getAttemptCount() + ", cursor=" + job(laterJob.getId()).getLastEntitlementId()
                + ", error=" + job(laterJob.getId()).getLastError());
        assertEquals(11L, balance(laterReader));
        assertEquals(1, adjustmentCount(laterChapter));
        int completedAttempts = job(laterJob.getId()).getAttemptCount();
        worker.processBatch();
        assertEquals(1, adjustmentCount(laterChapter), "completed jobs are not selected again");
        assertEquals(completedAttempts, job(laterJob.getId()).getAttemptCount());

        // An administrator can requeue without resetting the committed cursor or lifetime attempts.
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                failingReader.getUsername(), "", List.of(new SimpleGrantedAuthority("ROLE_READER"))));
        try { assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> recovery.requeueFailedJob(failingJob.getId())); }
        finally { SecurityContextHolder.clearContext(); }
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                admin.getUsername(), "", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        try { recovery.requeueFailedJob(failingJob.getId()); }
        finally { SecurityContextHolder.clearContext(); }
        ChapterPriceReconciliation requeued = job(failingJob.getId());
        assertEquals("PENDING", requeued.getStatus());
        assertEquals(3, requeued.getAttemptCount());
        assertEquals(0, requeued.getCycleAttemptCount(), "admin recovery resets only the consecutive-failure cycle");
        assertEquals(0L, requeued.getLastEntitlementId());
        worker.processBatch();
        worker.processBatch();
        assertEquals("COMPLETED", job(failingJob.getId()).getStatus());
        assertEquals(5, job(failingJob.getId()).getAttemptCount());
        assertEquals(0, job(failingJob.getId()).getCycleAttemptCount());
        assertEquals(10L, balance(failingReader));
        assertEquals(1, adjustmentCount(failingChapter));

        // First 25 entitlements commit. A failure after the 26th adjustment insert rolls back
        // only that batch; retry resumes at the durable cursor and does not re-credit prior buyers.
        Chapter batchedChapter = chapter("cursor-batch");
        List<User> readers = new java.util.ArrayList<>();
        for (int i = 0; i < 26; i++) {
            User reader = fundedReader(admin, "cursor-reader-" + i);
            readers.add(reader);
            purchaseService.purchase(reader.getUsername(), batchedChapter.getId(), "buy-" + UUID.randomUUID());
        }
        ChapterPriceReconciliation batchJob = queueDecrease(batchedChapter, 8_000);
        failAdjustmentForChapter.set(batchedChapter.getId());
        failAdjustmentCall.set(26);
        adjustmentCall.set(0);

        worker.processBatch();
        ChapterPriceReconciliation committedCursor = job(batchJob.getId());
        assertTrue(committedCursor.getLastEntitlementId() > 0);
        assertEquals(1, committedCursor.getAttemptCount(), "a committed batch counts as one processing attempt");
        assertEquals(25, adjustmentCount(batchedChapter));
        for (int i = 0; i < 25; i++) assertEquals(10L, balance(readers.get(i)));
        assertEquals(7L, balance(readers.get(25)));

        worker.processBatch();
        ChapterPriceReconciliation failedSecondBatch = job(batchJob.getId());
        assertEquals("PENDING", failedSecondBatch.getStatus());
        assertEquals(2, failedSecondBatch.getAttemptCount(), "a rolled-back batch is counted once by the recorder");
        assertEquals(1, failedSecondBatch.getCycleAttemptCount());
        assertEquals(committedCursor.getLastEntitlementId(), failedSecondBatch.getLastEntitlementId());
        assertEquals(25, adjustmentCount(batchedChapter));
        assertEquals(7L, balance(readers.get(25)));
        assertEquals(0L, ledgerCredits(readers.get(25)));

        failAdjustmentForChapter.set(-1);
        worker.processBatch();
        worker.processBatch();
        assertEquals("COMPLETED", job(batchJob.getId()).getStatus());
        assertEquals(26, adjustmentCount(batchedChapter));
        for (User reader : readers) assertEquals(10L, balance(reader));
        assertEquals(1L, ledgerCredits(readers.get(0)));
        assertEquals(1L, ledgerCredits(readers.get(25)));
    }

    private void installFailureInjection() {
        doAnswer(invocation -> {
            Object result = invocation.callRealMethod();
            Long userId = invocation.getArgument(0);
            if (userId.equals(failWalletForUser.get())) throw new IllegalStateException("simulated post-wallet failure");
            return result;
        }).when(walletOperations).chapterPriceDecreaseCredit(any(), any(long.class), any());
        doAnswer(invocation -> {
            ChapterPriceAdjustment adjustment = invocation.getArgument(0);
            entityManager.persist(adjustment);
            entityManager.flush();
            if (adjustment.getChapterId().equals(failAdjustmentForChapter.get())
                    && adjustmentCall.incrementAndGet() == failAdjustmentCall.get()) {
                throw new IllegalStateException("simulated post-adjustment failure");
            }
            return adjustment;
        }).when(adjustmentSpy).saveAndFlush(any(ChapterPriceAdjustment.class));
    }

    private User fundedReader(User admin, String prefix) {
        User reader = user(UserRole.READER, prefix);
        credits.credit(reader.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                20, "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, "Reconciliation test wallet"));
        return reader;
    }

    private Chapter purchasedChapter(User buyer, String label) {
        Chapter chapter = chapter(label);
        purchaseService.purchase(buyer.getUsername(), chapter.getId(), "purchase-" + UUID.randomUUID());
        return chapter;
    }

    private Chapter chapter(String label) {
        Novel novel = new Novel(); novel.setAuthorUsername(label); novel.setTitle(label);
        novel.setSourceLanguage(Language.ENGLISH); novel.setStatus(NovelStatus.ONGOING);
        novel = novels.saveAndFlush(novel);
        Chapter chapter = new Chapter(); chapter.setNovelId(novel.getId()); chapter.setChapterNumber("1");
        chapter.setState(ChapterState.EDITED); chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL);
        chapter = chapters.saveAndFlush(chapter);
        ChapterEdition edition = new ChapterEdition(); edition.setChapterId(chapter.getId());
        edition.setTitle("Chapter " + label); edition.setContent("x".repeat(10_001));
        editions.saveAndFlush(edition);
        return chapter;
    }

    private ChapterPriceReconciliation queueDecrease(Chapter chapter, int newCharacterCount) {
        ChapterEdition updated = translation.saveEdition(chapter.getId(), "Updated chapter", "x".repeat(newCharacterCount));
        return jobs.findAll().stream().filter(job -> job.getChapterId().equals(chapter.getId())
                && job.getEditionVersion() == updated.getContentVersion()).findFirst().orElseThrow();
    }

    private User user(UserRole role, String prefix) {
        String name = prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        User user = new User(); user.setUsername(name); user.setEmail(name + "@example.test");
        user.setPasswordHash("test-hash"); user.setRole(role);
        return users.saveAndFlush(user);
    }

    private ChapterPriceReconciliation job(Long id) { return jobs.findById(id).orElseThrow(); }
    private long balance(User user) { return wallets.findByUserIdAndCurrencyId(user.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance(); }
    private long ledgerCredits(User user) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wallet_ledger_entries WHERE user_id=? AND transaction_type='CHAPTER_PRICE_DECREASE_CREDIT'", Long.class, user.getId());
    }
    private int adjustmentCount(Chapter chapter) {
        return (int) adjustments.findAll().stream().filter(row -> row.getChapterId().equals(chapter.getId())).count();
    }
}
