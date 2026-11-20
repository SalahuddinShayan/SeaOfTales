package com.seaoftales.content;

import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPriceAdjustmentRepository;
import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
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
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/** Exercises the real batch transaction while simulating an unavailable failure-recorder transaction. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reconciliation_recorder_failure;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "seaoftales.chapter-price-reconciliation.max-attempts=3",
        "seaoftales.chapter-price-reconciliation.base-delay-ms=0",
        "seaoftales.chapter-price-reconciliation.schedule-delay=PT1H"
})
class ChapterPriceReconciliationFailureRecorderFailureTest {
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
    @Autowired private AdminWalletCreditService credits;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;

    @MockitoBean private ChapterPriceReconciliationFailureRecorder failures;
    @MockitoSpyBean private WalletOperationService walletOperations;

    @Test
    void recorderFailureIsSurfacedAfterTheBatchTransactionRollsBack() {
        User admin = user(UserRole.ADMIN, "recorder-admin");
        User buyer = user(UserRole.READER, "recorder-buyer");
        credits.credit(buyer.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                20, "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, "Reconciliation test wallet"));

        Chapter chapter = chapter("recorder-failure");
        purchaseService.purchase(buyer.getUsername(), chapter.getId(), "purchase-" + UUID.randomUUID());
        ChapterEntitlement entitlementBefore = entitlements.findByBuyerUserIdAndChapterId(buyer.getId(), chapter.getId())
                .orElseThrow();
        ChapterEdition updated = translation.saveEdition(chapter.getId(), "Updated chapter", "x".repeat(8_000));
        ChapterPriceReconciliation jobBefore = jobs.findAll().stream()
                .filter(job -> job.getChapterId().equals(chapter.getId())
                        && job.getEditionVersion() == updated.getContentVersion())
                .findFirst().orElseThrow();

        IllegalStateException processingFailure = new IllegalStateException("simulated post-wallet batch failure");
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw processingFailure;
        }).when(walletOperations).chapterPriceDecreaseCredit(any(), any(long.class), any());

        IllegalStateException recordingFailure = new IllegalStateException("simulated failure-recorder database failure");
        doThrow(recordingFailure).when(failures).recordFailureIfUnchanged(eq(jobBefore.getId()),
                eq(jobBefore.getLastEntitlementId()), eq(jobBefore.getAttemptCount()), any());

        ChapterPriceReconciliationBatchException surfaced = assertThrows(
                ChapterPriceReconciliationBatchException.class, worker::processBatch);

        assertEquals(jobBefore.getId(), surfaced.jobId());
        assertSame(processingFailure, surfaced.getCause(), "the original batch failure remains primary");
        assertArrayEquals(new Throwable[]{recordingFailure}, surfaced.getSuppressed(),
                "the failure-recorder exception remains explicitly associated with the primary failure");
        verify(failures).recordFailureIfUnchanged(eq(jobBefore.getId()),
                eq(jobBefore.getLastEntitlementId()), eq(jobBefore.getAttemptCount()), any());

        // The batch transaction rolled back, and failure metadata did not commit: no durable backoff can
        // be promised while the failure recorder cannot write to the database.
        ChapterPriceReconciliation jobAfter = jobs.findById(jobBefore.getId()).orElseThrow();
        assertEquals("PENDING", jobAfter.getStatus());
        assertEquals(0, jobAfter.getAttemptCount());
        assertEquals(0, jobAfter.getCycleAttemptCount());
        assertNull(jobAfter.getNextAttemptAt());
        assertNull(jobAfter.getLastFailureAt());
        assertNull(jobAfter.getLastError());
        assertEquals(jobBefore.getLastEntitlementId(), jobAfter.getLastEntitlementId());

        ChapterEntitlement entitlementAfter = entitlements.findByBuyerUserIdAndChapterId(buyer.getId(), chapter.getId())
                .orElseThrow();
        assertEquals(entitlementBefore.getReconciledEditionVersion(), entitlementAfter.getReconciledEditionVersion());
        assertEquals(entitlementBefore.getReconciledPrice(), entitlementAfter.getReconciledPrice());
        assertEquals(7L, wallets.findByUserIdAndCurrencyId(buyer.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM wallet_ledger_entries "
                + "WHERE user_id=? AND transaction_type='CHAPTER_PRICE_DECREASE_CREDIT'", Long.class, buyer.getId()));
        assertTrue(adjustments.findAll().stream().noneMatch(row -> row.getChapterId().equals(chapter.getId())));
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
}
