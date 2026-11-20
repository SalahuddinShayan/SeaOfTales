package com.seaoftales.mysqlverification;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPriceReconciliationRepository;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterAccessPolicy;
import com.seaoftales.content.service.ChapterAccessService;
import com.seaoftales.content.service.ChapterPriceReconciliationWorker;
import com.seaoftales.content.service.ChapterPurchaseService;
import com.seaoftales.content.service.TranslationProcessingService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import com.seaoftales.wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/seaoftales",
        "spring.datasource.username=seaoftales_app",
        "spring.datasource.password=${SEAOFTALES_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=false",
        "seaoftales.chapter-price-reconciliation.schedule-delay=PT1H"
})
@ActiveProfiles("dev")
@Transactional
@EnabledIfSystemProperty(named = "seaoftales.mysql.integration", matches = "true")
class MySqlWorkflowVerificationTest {
    @MockitoBean private JavaMailSender mailSender;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private ChapterPurchaseRepository purchases;
    @Autowired private ChapterEntitlementRepository entitlements;
    @Autowired private ChapterPriceReconciliationRepository reconciliations;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private WalletService walletService;
    @Autowired private ChapterPurchaseService purchaseService;
    @Autowired private ChapterAccessPolicy accessPolicy;
    @Autowired private ChapterAccessService accessService;
    @Autowired private TranslationProcessingService translation;
    @Autowired private ChapterPriceReconciliationWorker worker;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void mysqlWalletPurchaseEntitlementReconciliationAndAvailabilityFlow() {
        String marker = UUID.randomUUID().toString().replace("-", "");
        User admin = user("mysql_admin_" + marker, UserRole.ADMIN);
        User buyer = user("mysql_buyer_" + marker, UserRole.READER);
        User stranger = user("mysql_stranger_" + marker, UserRole.READER);
        credits.credit(buyer.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                40, "mysql-credit-" + marker, WalletCreditReason.INTERNAL_TESTING, "MySQL workflow verification"));

        Novel novel = new Novel();
        novel.setAuthorUsername("mysql-verification");
        novel.setTitle("MySQL verification " + marker);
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
        edition.setTitle("MySQL test chapter");
        edition.setContent("x".repeat(10_001));
        editions.saveAndFlush(edition);

        assertEquals("PURCHASE_REQUIRED", accessPolicy.resolve(novel.getId(), chapter.getId(),
                buyer.getId(), buyer.getUsername()).outcome());
        assertEquals("PURCHASE_REQUIRED", accessPolicy.resolve(novel.getId(), chapter.getId(),
                stranger.getId(), stranger.getUsername()).outcome());

        String purchaseKey = "mysql-purchase-" + marker;
        ChapterPurchaseService.PurchaseResult purchase = purchaseService.purchase(
                buyer.getUsername(), chapter.getId(), purchaseKey);
        ChapterPurchaseService.PurchaseResult retry = purchaseService.purchase(
                buyer.getUsername(), chapter.getId(), purchaseKey);
        assertEquals("PURCHASED", purchase.outcome());
        assertEquals(13L, purchase.amount());
        assertEquals(purchase.purchaseId(), retry.purchaseId());
        assertTrue(purchases.findByBuyerUserIdAndIdempotencyKey(buyer.getId(), purchaseKey).isPresent());
        assertTrue(entitlements.existsByBuyerUserIdAndChapterId(buyer.getId(), chapter.getId()));
        assertEquals(27L, wallets.findByUserIdAndCurrencyId(buyer.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(-13L, jdbc.queryForObject(
                "SELECT SUM(amount) FROM wallet_ledger_entries WHERE user_id=? AND transaction_type='CHAPTER_PURCHASE_DEBIT'",
                Long.class, buyer.getId()));

        walletService.debit(buyer.getId(), 2, "mysql-debit-" + marker);
        assertEquals(25L, wallets.findByUserIdAndCurrencyId(buyer.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals("READABLE", accessPolicy.resolve(novel.getId(), chapter.getId(),
                buyer.getId(), buyer.getUsername()).outcome());
        assertEquals("PURCHASE_REQUIRED", accessPolicy.resolve(novel.getId(), chapter.getId(),
                stranger.getId(), stranger.getUsername()).outcome());
        assertNotNull(accessPolicy.resolve(novel.getId(), chapter.getId(),
                buyer.getId(), buyer.getUsername()).reader());

        ChapterEdition changed = translation.saveEdition(chapter.getId(), "MySQL test chapter",
                "<p>" + "x".repeat(8_000) + "</p>");
        assertTrue(reconciliations.existsByChapterIdAndEditionVersion(chapter.getId(), changed.getContentVersion()));
        worker.processBatch();
        worker.processBatch();
        assertEquals("COMPLETED", jdbc.queryForObject(
                "SELECT status FROM chapter_price_reconciliations WHERE chapter_id=? AND edition_version=?",
                String.class, chapter.getId(), changed.getContentVersion()));
        assertEquals(1L, jdbc.queryForObject(
                "SELECT COUNT(*) FROM chapter_price_adjustments WHERE chapter_id=?", Long.class, chapter.getId()));
        assertEquals(1L, jdbc.queryForObject(
                "SELECT COUNT(*) FROM wallet_ledger_entries WHERE user_id=? AND transaction_type='CHAPTER_PRICE_DECREASE_CREDIT'",
                Long.class, buyer.getId()));
        assertEquals(28L, wallets.findByUserIdAndCurrencyId(buyer.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(wallets.findByUserIdAndCurrencyId(buyer.getId(), CurrencyId.PLATFORM_CREDIT)
                        .orElseThrow().getBalance(),
                jdbc.queryForObject("SELECT SUM(amount) FROM wallet_ledger_entries WHERE user_id=?",
                        Long.class, buyer.getId()));

        Chapter current = chapters.findById(chapter.getId()).orElseThrow();
        accessService.setTemporarilyUnavailable(chapter.getId(), true, "MySQL verification",
                current.getAccessState(), current.getUpdatedAt());
        assertEquals("TEMPORARILY_UNAVAILABLE", accessPolicy.resolve(novel.getId(), chapter.getId(),
                buyer.getId(), buyer.getUsername()).outcome());
        current = chapters.findById(chapter.getId()).orElseThrow();
        accessService.setTemporarilyUnavailable(chapter.getId(), false, null,
                current.getAccessState(), current.getUpdatedAt());
        assertEquals("READABLE", accessPolicy.resolve(novel.getId(), chapter.getId(),
                buyer.getId(), buyer.getUsername()).outcome());
    }

    private User user(String username, UserRole role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("mysql-verification-only");
        user.setRole(role);
        return users.saveAndFlush(user);
    }
}
