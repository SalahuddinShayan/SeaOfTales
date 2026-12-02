package com.seaoftales.content;

import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.*;
import com.seaoftales.content.service.ChapterPurchaseService;
import com.seaoftales.content.service.TranslationProcessingService;
import com.seaoftales.content.service.ChapterPriceReconciliationWorker;
import com.seaoftales.content.service.ChapterAccessPolicy;
import com.seaoftales.content.service.ChapterAccessService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import com.seaoftales.comment.service.CommentService;
import com.seaoftales.comment.enums.CommentTargetType;
import com.seaoftales.comment.enums.CommentVoteType;
import com.seaoftales.comment.enums.CommentReportCategory;
import com.seaoftales.reaction.service.ReactionService;
import com.seaoftales.reaction.enums.ReactionTargetType;
import com.seaoftales.reaction.enums.ReactionType;
import com.seaoftales.identity.service.PublicProfileActivityService;
import com.seaoftales.wallet.service.WalletException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:chapter_purchase_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@Transactional
class ChapterPurchaseIntegrationTest {
    @Autowired UserRepository users; @Autowired NovelRepository novels; @Autowired ChapterRepository chapters;
    @Autowired ChapterEditionRepository editions; @Autowired ChapterPurchaseRepository purchases;
    @Autowired ChapterEntitlementRepository entitlements; @Autowired ChapterPurchaseService service;
    @Autowired AdminWalletCreditService credits; @Autowired WalletAccountRepository wallets; @Autowired WalletLedgerRepository ledger;
    @Autowired TranslationProcessingService translation; @Autowired ChapterPriceReconciliationWorker reconciliation;
    @Autowired ChapterAccessPolicy accessPolicy; @Autowired ChapterAccessService accessService;
    @Autowired CommentService comments; @Autowired ReactionService reactions; @Autowired PublicProfileActivityService activity;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    @Test void purchaseDebitsOnceCreatesPermanentEntitlementAndSnapshotsPrice() {
        User admin=createUser(UserRole.ADMIN,"purchase-admin"); User reader=createUser(UserRole.READER,"purchase-reader");
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(20,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"x".repeat(10_001));
        String key="purchase-"+UUID.randomUUID();
        var result=service.purchase(reader.getUsername(),chapter.getId(),key);
        var retry=service.purchase(reader.getUsername(),chapter.getId(),key);
        assertEquals("PURCHASED",result.outcome()); assertEquals(13,result.amount());
        assertEquals(result.purchaseId(),retry.purchaseId()); assertEquals(13,retry.amount());
        assertEquals(1,purchases.count()); assertEquals(1,entitlements.count());
        var wallet=wallets.findByUserIdAndCurrencyId(reader.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(7,wallet.getBalance()); assertEquals(-13,jdbc.queryForObject("SELECT SUM(amount) FROM wallet_ledger_entries WHERE user_id=? AND transaction_type='CHAPTER_PURCHASE_DEBIT'",Long.class,reader.getId()));
        assertEquals(13,purchases.findById(result.purchaseId()).orElseThrow().getAmountCharged());
    }

    @Test void insufficientBalanceAndNonPurchasableStatesDoNotCreateCharges() {
        User admin=createUser(UserRole.ADMIN,"purchase-admin2"); User reader=createUser(UserRole.READER,"purchase-reader2");
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"x".repeat(1000));
        assertThrows(WalletException.class,()->service.purchase(reader.getUsername(),chapter.getId(),"poor-"+UUID.randomUUID()));
        assertEquals(0,purchases.count()); assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM wallet_ledger_entries WHERE transaction_type='CHAPTER_PURCHASE_DEBIT'",Long.class));
        Chapter malformed=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"not used");
        ChapterEdition malformedEdition=editions.findByChapterId(malformed.getId()).orElseThrow();
        malformedEdition.setContent("<p><br></p>"); editions.saveAndFlush(malformedEdition);
        assertEquals("edition_unavailable",assertThrows(ChapterPurchaseService.PurchaseException.class,
                ()->service.purchase(reader.getUsername(),malformed.getId(),"empty-"+UUID.randomUUID())).code());
        chapter.setAccessState(ChapterAccessState.RELEASED); chapters.saveAndFlush(chapter);
        assertEquals("already_public",assertThrows(ChapterPurchaseService.PurchaseException.class,
                ()->service.purchase(reader.getUsername(),chapter.getId(),"free-"+UUID.randomUUID())).code());
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_AD_WALL); chapters.saveAndFlush(chapter);
        assertEquals("unsupported_access_mode",assertThrows(ChapterPurchaseService.PurchaseException.class,
                ()->service.purchase(reader.getUsername(),chapter.getId(),"ad-"+UUID.randomUUID())).code());
        assertEquals(0,purchases.count());
    }

    @Test void idempotencyKeyCannotBeReusedForAnotherChapter() {
        User admin=createUser(UserRole.ADMIN,"key-admin"); User reader=createUser(UserRole.READER,"key-reader");
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(10,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        Chapter first=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"first");
        Chapter second=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"second");
        String key="shared-"+UUID.randomUUID();
        service.purchase(reader.getUsername(),first.getId(),key);
        assertEquals("idempotency_conflict",assertThrows(ChapterPurchaseService.PurchaseException.class,
                ()->service.purchase(reader.getUsername(),second.getId(),key)).code());
        assertEquals(1,purchases.count()); assertEquals(1,entitlements.count());
        assertEquals(9,wallets.findByUserIdAndCurrencyId(reader.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance());
    }

    @Test void priceDecreasesCreditOnlyTheAdditionalDifferenceAndIncreasesNeverClawBack() {
        User admin=createUser(UserRole.ADMIN,"reconcile-admin"); User reader=createUser(UserRole.READER,"reconcile-reader"); User other=createUser(UserRole.READER,"reconcile-other");
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(30,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        credits.credit(other.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(30,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"x".repeat(10_001));
        service.purchase(reader.getUsername(),chapter.getId(),"buy-"+UUID.randomUUID());
        service.purchase(other.getUsername(),chapter.getId(),"buy-"+UUID.randomUUID());
        translation.saveEdition(chapter.getId(),"Chapter one","<p>"+"x".repeat(8_000)+"</p>");
        reconciliation.processBatch();
        var wallet=wallets.findByUserIdAndCurrencyId(reader.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(20,wallet.getBalance()); // 30 - 13 + 3 (price 13 to 10)
        assertEquals(20,wallets.findByUserIdAndCurrencyId(other.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance());
        assertEquals(false, wallet.getBalance() < 0);
        // Worker cursor completes once it observes no additional entitlements.
        reconciliation.processBatch();
        translation.saveEdition(chapter.getId(),"Chapter one","<p>"+"x".repeat(6_000)+"</p>");
        reconciliation.processBatch();
        assertEquals(22,wallets.findByUserIdAndCurrencyId(reader.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance());
        assertEquals(22,wallets.findByUserIdAndCurrencyId(other.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance());
        translation.saveEdition(chapter.getId(),"Chapter one","<p>"+"x".repeat(7_000)+"</p>");
        reconciliation.processBatch();
        assertEquals(22,wallets.findByUserIdAndCurrencyId(reader.getId(),CurrencyId.PLATFORM_CREDIT).orElseThrow().getBalance());
    }

    @Test void accessResolutionProtectsContentAndTemporaryUnpublishingPreservesEntitlement() {
        User admin=createUser(UserRole.ADMIN,"access-admin"); User reader=createUser(UserRole.READER,"access-reader");
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"reader text");
        var locked=accessPolicy.resolve(chapter.getNovelId(),chapter.getId(),reader.getId(),reader.getUsername());
        assertEquals("PURCHASE_REQUIRED",locked.outcome()); assertNull(locked.reader()); assertNotNull(locked.price());
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_AD_WALL); chapters.saveAndFlush(chapter);
        assertEquals("UNSUPPORTED_ACCESS_MODE",accessPolicy.resolve(chapter.getNovelId(),chapter.getId(),reader.getId(),reader.getUsername()).outcome());
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL); chapters.saveAndFlush(chapter);
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(5,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        service.purchase(reader.getUsername(),chapter.getId(),"access-buy-"+UUID.randomUUID());
        assertEquals("READABLE",accessPolicy.resolve(chapter.getNovelId(),chapter.getId(),reader.getId(),reader.getUsername()).outcome());
        chapter.setAccessState(null); chapters.saveAndFlush(chapter);
        assertEquals("NOT_FOUND", accessPolicy.resolve(chapter.getNovelId(), chapter.getId(), reader.getId(), reader.getUsername()).outcome());
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL); chapters.saveAndFlush(chapter);
        assertEquals("READABLE", accessPolicy.resolve(chapter.getNovelId(), chapter.getId(), reader.getId(), reader.getUsername()).outcome());
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_AD_WALL); chapters.saveAndFlush(chapter);
        assertEquals("READABLE", accessPolicy.resolve(chapter.getNovelId(), chapter.getId(), reader.getId(), reader.getUsername()).outcome());
        accessService.setTemporarilyUnavailable(chapter.getId(),true,"Maintenance",chapter.getAccessState(),chapter.getUpdatedAt());
        var unavailable=accessPolicy.resolve(chapter.getNovelId(),chapter.getId(),reader.getId(),reader.getUsername());
        assertEquals("TEMPORARILY_UNAVAILABLE",unavailable.outcome()); assertNull(unavailable.reader());
        Chapter refreshed=chapters.findById(chapter.getId()).orElseThrow();
        accessService.setTemporarilyUnavailable(chapter.getId(),false,null,refreshed.getAccessState(),refreshed.getUpdatedAt());
        assertEquals("READABLE",accessPolicy.resolve(chapter.getNovelId(),chapter.getId(),reader.getId(),reader.getUsername()).outcome());
        chapter.setAccessState(ChapterAccessState.RELEASED); chapters.saveAndFlush(chapter);
        assertEquals("READABLE", accessPolicy.resolve(chapter.getNovelId(), chapter.getId(), null, null).outcome());
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL); chapters.saveAndFlush(chapter);
        var originalPurchase = purchases.findByBuyerUserIdAndChapterId(reader.getId(), chapter.getId()).orElseThrow();
        purchases.delete(originalPurchase); purchases.flush();
        assertEquals("PURCHASE_REQUIRED", accessPolicy.resolve(chapter.getNovelId(), chapter.getId(), reader.getId(), reader.getUsername()).outcome());

        Chapter invalid = chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL, "temporary body");
        ChapterEdition invalidEdition = editions.findByChapterId(invalid.getId()).orElseThrow();
        invalidEdition.setContent("<p><br></p>"); editions.saveAndFlush(invalidEdition);
        assertEquals("NOT_FOUND", accessPolicy.resolve(invalid.getNovelId(), invalid.getId(), reader.getId(), reader.getUsername()).outcome());
    }

    @Test void purchaseEndpointRequiresAuthenticationAndUsesAuthenticatedBuyer() throws Exception {
        User admin=createUser(UserRole.ADMIN,"http-admin"); User reader=createUser(UserRole.READER,"http-reader");
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(5,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"one chapter");
        mvc.perform(post("/api/chapters/{id}/purchase",chapter.getId()).with(csrf()).header("Idempotency-Key","http-purchase"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/chapters/{id}/purchase",chapter.getId()).with(csrf()).with(user(reader.getUsername()).roles("READER"))
                        .header("Idempotency-Key","http-purchase"))
                .andExpect(status().isOk());
        assertEquals(true,entitlements.existsByBuyerUserIdAndChapterId(reader.getId(),chapter.getId()));
    }

    @Test void accessResolutionSeparatesGuestAndAuthenticatedPurchaseRequiredWithoutReturningText() throws Exception {
        User reader=createUser(UserRole.READER,"resolve-reader");
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"private body");
        mvc.perform(get("/api/novels/{novel}/chapters/{chapter}/access",chapter.getNovelId(),chapter.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.outcome").value("AUTHENTICATION_REQUIRED"))
                .andExpect(jsonPath("$.reader").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.walletBalance").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get("/api/novels/{novel}/chapters/{chapter}/access",chapter.getNovelId(),chapter.getId())
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.outcome").value("PURCHASE_REQUIRED"))
                .andExpect(jsonPath("$.price").value(1)).andExpect(jsonPath("$.walletBalance").value(0))
                .andExpect(jsonPath("$.reader").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test void lifecyclePaywallStateIsListedLockedAndReadableOnlyAfterCompletedPurchase() throws Exception {
        User admin=createUser(UserRole.ADMIN,"lifecycle-paywall-admin");
        User reader=createUser(UserRole.READER,"lifecycle-paywall-reader");
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"private lifecycle content");
        chapter.setState(ChapterState.EARLY_ACCESS_PAYWALL);
        chapter.setAccessState(null);
        chapters.saveAndFlush(chapter);
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(
                5,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));

        String lockedResponse=mvc.perform(get("/api/novels/{novel}/chapters/{chapter}/public",chapter.getNovelId(),chapter.getId())
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.outcome").value("PURCHASE_REQUIRED"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(lockedResponse.contains("private lifecycle content"));

        service.purchase(reader.getUsername(),chapter.getId(),"lifecycle-buy-"+UUID.randomUUID());

        mvc.perform(get("/api/novels/{novel}/chapters/{chapter}/public",chapter.getNovelId(),chapter.getId())
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                        .andExpect(jsonPath("$.chapter.content").value("<p>private lifecycle content</p>"));

        Chapter released=chapter(ChapterAccessState.RELEASED,"public lifecycle content");
        released.setState(ChapterState.RELEASED);
        released.setAccessState(null);
        chapters.saveAndFlush(released);
        mvc.perform(get("/api/novels/{novel}/chapters/{chapter}/public",released.getNovelId(),released.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapter.content").value("<p>public lifecycle content</p>"));
    }

    @Test void entitledReadersUseExistingDiscussionsAndReactionsButProfileFeedsStayPublicSafe() {
        User admin=createUser(UserRole.ADMIN,"discussion-admin"); User reader=createUser(UserRole.READER,"discussion-reader");
        User stranger=createUser(UserRole.READER,"discussion-stranger");
        credits.credit(reader.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(5,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Seed for test"));
        Chapter chapter=chapter(ChapterAccessState.EARLY_ACCESS_PAYWALL,"discussion chapter");
        service.purchase(reader.getUsername(),chapter.getId(),"discussion-buy-"+UUID.randomUUID());
        assertThrows(RuntimeException.class,()->comments.list(CommentTargetType.CHAPTER,chapter.getId(),stranger.getUsername(),0,20));
        assertThrows(RuntimeException.class,()->reactions.summary(ReactionTargetType.CHAPTER,chapter.getId(),stranger.getUsername()));
        var comment=comments.create(reader.getUsername(),CommentTargetType.CHAPTER,chapter.getId(),"Visible to the purchaser");
        assertThrows(RuntimeException.class,()->comments.edit(stranger.getUsername(),comment.id(),"Unauthorized edit"));
        assertThrows(RuntimeException.class,()->comments.toggleVote(stranger.getUsername(),comment.id(),CommentVoteType.LIKE));
        assertThrows(RuntimeException.class,()->comments.report(stranger.getUsername(),comment.id(),CommentReportCategory.SPAM));
        assertThrows(RuntimeException.class,()->comments.delete(stranger.getUsername(),comment.id()));
        reactions.toggle(reader.getUsername(),ReactionTargetType.CHAPTER,chapter.getId(),ReactionType.LOVE);
        assertEquals(1,reactions.summary(ReactionTargetType.CHAPTER,chapter.getId(),reader.getUsername()).total());
        assertEquals(0,activity.comments(reader.getUsername(),0,20).totalElements());
    }

    private User createUser(UserRole role,String prefix){
        User user=new User(); user.setUsername(prefix+UUID.randomUUID().toString().substring(0,8));
        user.setEmail(user.getUsername()+"@example.test");user.setPasswordHash("test-hash");user.setRole(role);
        return users.saveAndFlush(user);
    }
    private Chapter chapter(ChapterAccessState state,String text){
        Novel novel=new Novel();novel.setAuthorUsername("author");novel.setTitle("Test novel");novel.setSourceLanguage(Language.ENGLISH);novel.setStatus(NovelStatus.ONGOING);
        novel=novels.saveAndFlush(novel);
        Chapter chapter=new Chapter();chapter.setNovelId(novel.getId());chapter.setChapterNumber("1");chapter.setState(ChapterState.EDITED);chapter.setAccessState(state);
        chapter=chapters.saveAndFlush(chapter);
        ChapterEdition edition=new ChapterEdition();edition.setChapterId(chapter.getId());edition.setTitle("Chapter one");edition.setContent("<p>"+text+"</p>");editions.saveAndFlush(edition);
        return chapter;
    }
}
