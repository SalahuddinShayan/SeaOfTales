package com.seaoftales.content;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEntitlement;
import com.seaoftales.content.entity.ChapterPurchase;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminPurchaseHistoryIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private ChapterPurchaseRepository purchases;
    @Autowired private ChapterEntitlementRepository entitlements;

    @Test
    void adminCanPageNewestFirstWithBuyerItemLedgerAndEntitlementReferencesWithoutSecrets() throws Exception {
        User buyerOne = createUser(UserRole.READER);
        User buyerTwo = createUser(UserRole.READER);
        Novel novel = novel();
        Chapter chapter = chapter(novel.getId());
        ChapterPurchase first = purchase(buyerOne, novel, chapter, "one-" + UUID.randomUUID());
        ChapterPurchase second = purchase(buyerTwo, novel, chapter, "two-" + UUID.randomUUID());

        mvc.perform(get("/api/admin/purchases").with(user("purchase_admin").roles("ADMIN"))
                        .param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].id").value(second.getId()))
                .andExpect(jsonPath("$.content[0].buyer.id").value(buyerTwo.getId()))
                .andExpect(jsonPath("$.content[0].buyer.username").value(buyerTwo.getUsername()))
                .andExpect(jsonPath("$.content[0].buyer.email").value(buyerTwo.getEmail()))
                .andExpect(jsonPath("$.content[0].novelId").value(novel.getId()))
                .andExpect(jsonPath("$.content[0].novelTitle").value(novel.getTitle()))
                .andExpect(jsonPath("$.content[0].chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.content[0].chapterNumber").value("12.5"))
                .andExpect(jsonPath("$.content[0].chapterTitle").value("Snapshot chapter title"))
                .andExpect(jsonPath("$.content[0].amountCharged").value(8))
                .andExpect(jsonPath("$.content[0].currencyId").value("PLATFORM_CREDIT"))
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].walletLedgerEntryId").value(second.getWalletLedgerEntryId()))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.id").value(second.getWalletLedgerEntryId()))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.transactionType").value("CHAPTER_PURCHASE_DEBIT"))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.amount").value(-8))
                .andExpect(jsonPath("$.content[0].entitlement.id").exists())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].idempotencyKey").doesNotExist())
                .andExpect(jsonPath("$.content[0].contentHash").doesNotExist());

        mvc.perform(get("/api/admin/purchases").with(user("purchase_admin").roles("ADMIN"))
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(first.getId()))
                .andExpect(jsonPath("$.content[0].buyer.username").value(buyerOne.getUsername()));
    }

    @Test
    void emptyResultsArePagedAndNonAdminAccessIsRejected() throws Exception {
        mvc.perform(get("/api/admin/purchases").with(user("purchase_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));

        mvc.perform(get("/api/admin/purchases").with(user("purchase_reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/purchases").with(user("purchase_admin").roles("ADMIN"))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingLinkedLedgerAndEntitlementRowsAreNotInvented() throws Exception {
        User buyer = createUser(UserRole.READER);
        Novel novel = novel();
        Chapter chapter = chapter(novel.getId());
        long missingLedgerId = Long.MAX_VALUE;
        purchases.saveAndFlush(new ChapterPurchase(buyer.getId(), chapter.getId(), novel.getId(),
                chapter.getChapterNumber(), "Snapshot chapter title", 91L, 3L, Instant.now(),
                "sensitive-content-hash", 8, CurrencyId.PLATFORM_CREDIT, missingLedgerId,
                "orphan-" + UUID.randomUUID()));

        mvc.perform(get("/api/admin/purchases").with(user("purchase_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].walletLedgerEntryId").value(missingLedgerId))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].entitlement").value(org.hamcrest.Matchers.nullValue()));
    }

    private User createUser(UserRole role) {
        String username = "purchase_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-only-sensitive-hash");
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    private Novel novel() {
        Novel novel = new Novel();
        novel.setAuthorUsername("test_author");
        novel.setTitle("Purchase audit novel " + UUID.randomUUID());
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setStatus(NovelStatus.ONGOING);
        return novels.saveAndFlush(novel);
    }

    private Chapter chapter(Long novelId) {
        Chapter chapter = new Chapter();
        chapter.setNovelId(novelId);
        chapter.setChapterNumber("12.5");
        chapter.setState(ChapterState.EDITED);
        return chapters.saveAndFlush(chapter);
    }

    private ChapterPurchase purchase(User buyer, Novel novel, Chapter chapter, String key) {
        WalletAccount wallet = wallets.saveAndFlush(new WalletAccount(buyer.getId(), CurrencyId.PLATFORM_CREDIT));
        WalletLedgerEntry entry = ledger.saveAndFlush(new WalletLedgerEntry(wallet.getId(), buyer.getId(),
                CurrencyId.PLATFORM_CREDIT, -8, 2, WalletTransactionType.CHAPTER_PURCHASE_DEBIT,
                "purchase-ledger-" + key, buyer.getId()));
        Instant editionUpdatedAt = Instant.now();
        ChapterPurchase purchase = purchases.saveAndFlush(new ChapterPurchase(buyer.getId(), chapter.getId(),
                novel.getId(), chapter.getChapterNumber(), "Snapshot chapter title", 91L, 3L,
                editionUpdatedAt, "sensitive-content-hash", 8, CurrencyId.PLATFORM_CREDIT,
                entry.getId(), key));
        entitlements.saveAndFlush(new ChapterEntitlement(buyer.getId(), chapter.getId(), purchase.getId(),
                8, 91L, 3L, "sensitive-content-hash"));
        return purchase;
    }
}
