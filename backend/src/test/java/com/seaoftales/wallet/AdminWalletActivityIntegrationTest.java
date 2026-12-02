package com.seaoftales.wallet;

import com.seaoftales.content.entity.ChapterPurchase;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin_wallet_activity_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional
class AdminWalletActivityIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private ChapterPurchaseRepository purchases;
    @Autowired private PearlGiftRepository gifts;

    @Test
    void adminCanPageNewestFirstAcrossOwnersWithAuditAndRelatedRecordsWithoutSecrets() throws Exception {
        User firstOwner = createUser(UserRole.READER);
        User secondOwner = createUser(UserRole.READER);
        User adminActor = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        WalletAccount firstWallet = wallet(firstOwner);
        WalletAccount secondWallet = wallet(secondOwner);

        WalletLedgerEntry purchaseEntry = entry(firstWallet, firstOwner, firstOwner,
                WalletTransactionType.CHAPTER_PURCHASE_DEBIT, -8, 42, null, null);
        ChapterPurchase purchase = new ChapterPurchase(firstOwner.getId(), 35L, 12L, "5", "Snapshot chapter",
                9L, 2L, Instant.now(), "private-content-hash", 8L, CurrencyId.PLATFORM_CREDIT,
                purchaseEntry.getId(), "private-purchase-key-" + UUID.randomUUID());
        purchases.saveAndFlush(purchase);

        WalletLedgerEntry giftEntry = entry(secondWallet, secondOwner, secondOwner,
                WalletTransactionType.PEARL_GIFT_DEBIT, -4, 6, null, null);
        PearlGift gift = gifts.saveAndFlush(new PearlGift(secondOwner.getId(), author.getId(), 2,
                4, PearlGiftSourceType.AUTHOR_PROFILE, null, null, giftEntry.getId(),
                "private-gift-key-" + UUID.randomUUID()));

        WalletLedgerEntry creditEntry = entry(secondWallet, secondOwner, adminActor,
                WalletTransactionType.ADMINISTRATIVE_CREDIT, 20, 26,
                WalletCreditReason.SUPPORT_ADJUSTMENT, "Reviewed support adjustment");

        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_admin").roles("ADMIN"))
                        .param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content[0].id").value(creditEntry.getId()))
                .andExpect(jsonPath("$.content[0].owner.id").value(secondOwner.getId()))
                .andExpect(jsonPath("$.content[0].owner.username").value(secondOwner.getUsername()))
                .andExpect(jsonPath("$.content[0].transactionType").value("ADMINISTRATIVE_CREDIT"))
                .andExpect(jsonPath("$.content[0].amount").value(20))
                .andExpect(jsonPath("$.content[0].currencyId").value("PLATFORM_CREDIT"))
                .andExpect(jsonPath("$.content[0].balanceAfter").value(26))
                .andExpect(jsonPath("$.content[0].actor.id").value(adminActor.getId()))
                .andExpect(jsonPath("$.content[0].actor.username").value(adminActor.getUsername()))
                .andExpect(jsonPath("$.content[0].actor.role").value("ADMIN"))
                .andExpect(jsonPath("$.content[0].creditReason").value("SUPPORT_ADJUSTMENT"))
                .andExpect(jsonPath("$.content[0].creditNote").value("Reviewed support adjustment"))
                .andExpect(jsonPath("$.content[0].owner.email").doesNotExist())
                .andExpect(jsonPath("$.content[0].idempotencyKey").doesNotExist())
                .andExpect(jsonPath("$.content[0].owner.passwordHash").doesNotExist());

        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_admin").roles("ADMIN"))
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(giftEntry.getId()))
                .andExpect(jsonPath("$.content[0].owner.id").value(secondOwner.getId()))
                .andExpect(jsonPath("$.content[0].amount").value(-4))
                .andExpect(jsonPath("$.content[0].balanceAfter").value(6))
                .andExpect(jsonPath("$.content[0].actor").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].relatedGiftId").value(gift.getId()))
                .andExpect(jsonPath("$.content[0].gift.sourceType").value("AUTHOR_PROFILE"));

        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_admin").roles("ADMIN"))
                        .param("page", "2").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(purchaseEntry.getId()))
                .andExpect(jsonPath("$.content[0].owner.id").value(firstOwner.getId()))
                .andExpect(jsonPath("$.content[0].amount").value(-8))
                .andExpect(jsonPath("$.content[0].transactionType").value("CHAPTER_PURCHASE_DEBIT"))
                .andExpect(jsonPath("$.content[0].relatedPurchaseId").value(purchase.getId()))
                .andExpect(jsonPath("$.content[0].purchase.status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].gift").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void missingOptionalRelatedRowsKeepTheLedgerEntries() throws Exception {
        User owner = createUser(UserRole.READER);
        WalletAccount wallet = wallet(owner);
        WalletLedgerEntry purchaseDebit = entry(wallet, owner, owner,
                WalletTransactionType.CHAPTER_PURCHASE_DEBIT, -3, 7, null, null);
        WalletLedgerEntry giftDebit = entry(wallet, owner, owner,
                WalletTransactionType.PEARL_GIFT_DEBIT, -2, 5, null, null);

        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_admin").roles("ADMIN"))
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(giftDebit.getId()))
                .andExpect(jsonPath("$.content[0].relatedGiftId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].gift").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[1].id").value(purchaseDebit.getId()))
                .andExpect(jsonPath("$.content[1].relatedPurchaseId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[1].purchase").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void emptyResultsArePagedAndNonAdminAccessIsRejected() throws Exception {
        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/wallet-activity").with(user("wallet_activity_admin").roles("ADMIN"))
                        .param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    private User createUser(UserRole role) {
        String username = "activity_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-only-sensitive-hash");
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    private WalletAccount wallet(User owner) {
        return wallets.saveAndFlush(new WalletAccount(owner.getId(), CurrencyId.PLATFORM_CREDIT));
    }

    private WalletLedgerEntry entry(WalletAccount wallet, User owner, User actor,
                                    WalletTransactionType type, long amount, long balanceAfter,
                                    WalletCreditReason reason, String note) {
        return ledger.saveAndFlush(new WalletLedgerEntry(wallet.getId(), owner.getId(),
                CurrencyId.PLATFORM_CREDIT, amount, balanceAfter, type,
                "activity-" + UUID.randomUUID(), actor.getId(), reason, note));
    }
}
