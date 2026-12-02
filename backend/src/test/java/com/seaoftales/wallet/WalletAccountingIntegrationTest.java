package com.seaoftales.wallet;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.service.WalletException;
import com.seaoftales.wallet.service.WalletService;
import org.springframework.dao.DataIntegrityViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wallet_accounting_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class WalletAccountingIntegrationTest {
    @Autowired private UserRepository users;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private WalletService walletService;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;

    private final List<Long> fixtureUserIds = new ArrayList<>();

    @AfterEach
    void cleanFixtures() {
        for (Long id : fixtureUserIds) {
            jdbc.update("DELETE FROM wallet_ledger_entries WHERE user_id = ? OR actor_user_id = ?", id, id);
            jdbc.update("DELETE FROM wallet_accounts WHERE user_id = ?", id);
            jdbc.update("DELETE FROM users WHERE id = ?", id);
        }
        fixtureUserIds.clear();
    }

    @Test
    void newWalletStartsAtZeroAndRepeatedRetrievalDoesNotDuplicateIt() {
        User reader = createUser(UserRole.READER);

        WalletDtos.WalletView first = walletService.currentWallet(reader.getUsername());
        WalletDtos.WalletView second = walletService.currentWallet(reader.getUsername());

        assertEquals(CurrencyId.PLATFORM_CREDIT, first.currencyId());
        assertEquals(0L, first.balance());
        assertEquals(first.balance(), second.balance());
        assertEquals(1L, wallets.countByUserIdAndCurrencyId(reader.getId(), CurrencyId.PLATFORM_CREDIT));
        assertEquals(0L, ledger.countByWalletId(wallets.findByUserIdAndCurrencyId(
                reader.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow().getId()));
    }

    @Test
    void creditDebitRetriesAndLedgerNetRemainConsistent() {
        User admin = createUser(UserRole.ADMIN);
        User recipient = createUser(UserRole.READER);
        String creditKey = "provision-" + UUID.randomUUID();
        WalletDtos.AdministrativeCreditRequest request = creditRequest(50, creditKey,
                WalletCreditReason.INTERNAL_TESTING, "Test wallet setup");
        WalletDtos.OperationReceipt credit = credits.credit(recipient.getId(), admin.getUsername(), request);
        WalletDtos.OperationReceipt retriedCredit = credits.credit(recipient.getId(), admin.getUsername(), request);
        WalletDtos.OperationReceipt debit = walletService.debit(recipient.getId(), 12, "debit-" + UUID.randomUUID());
        WalletDtos.OperationReceipt retriedDebit = walletService.debit(recipient.getId(), 12,
                findKeyForEntry(debit.ledgerEntryId()));

        assertEquals(credit.ledgerEntryId(), retriedCredit.ledgerEntryId());
        assertEquals(debit.ledgerEntryId(), retriedDebit.ledgerEntryId());
        assertEquals(50L, retriedCredit.resultingBalance());
        assertEquals(38L, retriedDebit.resultingBalance());
        var wallet = wallets.findByUserIdAndCurrencyId(recipient.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(38L, wallet.getBalance());
        assertEquals(wallet.getBalance(), ledger.sumAmountByWalletId(wallet.getId()));
        assertEquals(2L, ledger.countByWalletId(wallet.getId()));
        WalletLedgerEntry persistedCredit = ledger.findByIdempotencyKey(findKeyForEntry(credit.ledgerEntryId())).orElseThrow();
        WalletLedgerEntry persistedDebit = ledger.findByIdempotencyKey(findKeyForEntry(debit.ledgerEntryId())).orElseThrow();
        assertEquals(50L, persistedCredit.getBalanceAfter());
        assertEquals(WalletTransactionType.ADMINISTRATIVE_CREDIT, persistedCredit.getTransactionType());
        assertEquals(admin.getId(), persistedCredit.getActorUserId());
        assertEquals(WalletCreditReason.INTERNAL_TESTING, persistedCredit.getCreditReason());
        assertEquals("Test wallet setup", persistedCredit.getCreditNote());
        assertEquals(-12L, persistedDebit.getAmount());
        assertEquals(WalletTransactionType.INTERNAL_DEBIT, persistedDebit.getTransactionType());
        assertEquals(38L, persistedCredit.getAmount() + persistedDebit.getAmount());
    }

    @Test
    void insufficientAndInvalidAmountsDoNotChangeBalanceOrLedger() {
        User admin = createUser(UserRole.ADMIN);
        User recipient = createUser(UserRole.READER);
        WalletDtos.OperationReceipt credit = credits.credit(recipient.getId(), admin.getUsername(),
                creditRequest(10, "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, null));
        var wallet = wallets.findByUserIdAndCurrencyId(recipient.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();

        WalletException insufficient = assertThrows(WalletException.class,
                () -> walletService.debit(recipient.getId(), 11, "too-much-" + UUID.randomUUID()));
        assertEquals("insufficient_balance", insufficient.getCode());
        assertThrows(WalletException.class, () -> walletService.debit(recipient.getId(), 0, "zero-debit"));
        assertThrows(WalletException.class, () -> credits.credit(recipient.getId(), admin.getUsername(),
                creditRequest(-1, "negative-credit", WalletCreditReason.INTERNAL_TESTING, null)));
        assertEquals(10L, wallets.findById(wallet.getId()).orElseThrow().getBalance());
        assertEquals(1L, ledger.countByWalletId(wallet.getId()));
        assertNotEquals(0L, ledger.findByIdempotencyKey(findKeyForEntry(credit.ledgerEntryId())).orElseThrow().getAmount());
    }

    @Test
    void idempotencyKeyCannotBeReusedForDifferentParameters() {
        User admin = createUser(UserRole.ADMIN);
        User otherAdmin = createUser(UserRole.ADMIN);
        User recipient = createUser(UserRole.READER);
        String key = "event-" + UUID.randomUUID();
        credits.credit(recipient.getId(), admin.getUsername(),
                creditRequest(7, key, WalletCreditReason.PROMOTIONAL_EVENT, "Community event"));

        WalletException conflict = assertThrows(WalletException.class,
                () -> credits.credit(recipient.getId(), admin.getUsername(),
                        creditRequest(8, key, WalletCreditReason.PROMOTIONAL_EVENT, "Community event")));
        assertEquals("idempotency_conflict", conflict.getCode());
        assertThrows(WalletException.class, () -> walletService.debit(recipient.getId(), 7, key));
        assertThrows(WalletException.class, () -> credits.credit(otherAdmin.getId(), admin.getUsername(),
                creditRequest(7, key, WalletCreditReason.PROMOTIONAL_EVENT, "Community event")));
        assertThrows(WalletException.class, () -> credits.credit(recipient.getId(), otherAdmin.getUsername(),
                creditRequest(7, key, WalletCreditReason.PROMOTIONAL_EVENT, "Community event")));
        assertThrows(WalletException.class, () -> credits.credit(recipient.getId(), admin.getUsername(),
                creditRequest(7, key, WalletCreditReason.SUPPORT_ADJUSTMENT, "Community event")));
        assertEquals(7L, wallets.findByUserIdAndCurrencyId(recipient.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertTrue(wallets.findByUserIdAndCurrencyId(otherAdmin.getId(), CurrencyId.PLATFORM_CREDIT).isEmpty());
        assertEquals(1L, ledger.countByWalletId(wallets.findByUserIdAndCurrencyId(
                recipient.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow().getId()));
    }

    @Test
    void balanceOverflowIsRejectedWithoutAppendingAnotherEntry() {
        User admin = createUser(UserRole.ADMIN);
        User recipient = createUser(UserRole.READER);
        credits.credit(recipient.getId(), admin.getUsername(), creditRequest(Long.MAX_VALUE,
                "max-credit-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, null));

        assertThrows(WalletException.class, () -> credits.credit(recipient.getId(), admin.getUsername(),
                creditRequest(1, "overflow-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, null)));
        var wallet = wallets.findByUserIdAndCurrencyId(recipient.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(Long.MAX_VALUE, wallet.getBalance());
        assertEquals(1L, ledger.countByWalletId(wallet.getId()));
    }

    @Test
    void databaseConstraintsEnforceUniqueWalletsNonnegativeBalancesAndUniqueLedgerKeys() {
        User admin = createUser(UserRole.ADMIN);
        User recipient = createUser(UserRole.READER);
        credits.credit(recipient.getId(), admin.getUsername(), creditRequest(4,
                "constraint-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, null));
        WalletAccount wallet = wallets.findByUserIdAndCurrencyId(recipient.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();

        assertThrows(DataIntegrityViolationException.class,
                () -> wallets.saveAndFlush(new WalletAccount(recipient.getId(), CurrencyId.PLATFORM_CREDIT)));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE wallet_accounts SET balance = -1 WHERE id = ?", wallet.getId()));

        WalletLedgerEntry existing = ledger.findByIdempotencyKey(jdbc.queryForObject(
                "SELECT idempotency_key FROM wallet_ledger_entries WHERE user_id = ?", String.class, recipient.getId())).orElseThrow();
        WalletLedgerEntry duplicate = new WalletLedgerEntry(existing.getWalletId(), existing.getUserId(),
                existing.getCurrencyId(), existing.getAmount(), existing.getBalanceAfter(),
                existing.getTransactionType(), existing.getIdempotencyKey(), existing.getActorUserId());
        assertThrows(DataIntegrityViolationException.class, () -> ledger.saveAndFlush(duplicate));
        WalletLedgerEntry invalidZero = new WalletLedgerEntry(wallet.getId(), recipient.getId(), CurrencyId.PLATFORM_CREDIT,
                0, wallet.getBalance(), WalletTransactionType.ADMINISTRATIVE_CREDIT,
                "zero-ledger-" + UUID.randomUUID(), admin.getId());
        assertThrows(DataIntegrityViolationException.class, () -> ledger.saveAndFlush(invalidZero));
        assertEquals(4L, wallets.findById(wallet.getId()).orElseThrow().getBalance());
    }

    @Test
    void authenticatedUsersCanOnlyReadTheirOwnWalletAndNoPublicMutationRouteExists() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User first = createUser(UserRole.READER);
        User second = createUser(UserRole.READER);
        credits.credit(first.getId(), admin.getUsername(), creditRequest(9,
                "private-" + UUID.randomUUID(), WalletCreditReason.SUPPORT_ADJUSTMENT, "Balance correction"));

        mvc.perform(get("/api/wallet").with(user(first.getUsername()).roles("READER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(9));
        mvc.perform(get("/api/wallet").with(user(second.getUsername()).roles("READER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(0));
        mvc.perform(get("/api/wallet/ledger").with(user(second.getUsername()).roles("READER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/wallet/ledger").param("size", "51")
                        .with(user(second.getUsername()).roles("READER")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/wallet")).andExpect(status().isForbidden());
        mvc.perform(get("/api/wallet/" + first.getId()).with(user(second.getUsername()).roles("READER")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/wallet-credits/users/{id}", first.getId()).with(csrf())
                        .with(user(first.getUsername()).roles("READER"))
                        .contentType("application/json").content("{\"amount\":100,\"idempotencyKey\":\"x\",\"reason\":\"OTHER\",\"note\":\"Testing balance credit\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/wallet/credit").with(csrf()).with(user(first.getUsername()).roles("READER"))
                        .contentType("application/json").content("{\"amount\":100}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/wallet-credits/users/{id}", first.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json").content("{\"amount\":100,\"idempotencyKey\":\"x\",\"reason\":\"OTHER\",\"note\":\"Testing balance credit\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void concurrentInitializationAndDebitsCannotDuplicateOrOverspend() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User reader = createUser(UserRole.READER);
        credits.credit(reader.getId(), admin.getUsername(), creditRequest(10,
                "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, null));

        List<WalletDtos.WalletView> initialized = concurrently(8,
                () -> walletService.currentWallet(reader.getUsername()));
        assertEquals(1, initialized.stream().map(WalletDtos.WalletView::balance).distinct().count());
        assertEquals(1L, wallets.countByUserIdAndCurrencyId(reader.getId(), CurrencyId.PLATFORM_CREDIT));

        List<Throwable> outcomes = new ArrayList<>();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = List.of(
                    executor.submit(() -> runDebit(start, reader.getId(), "race-a-" + UUID.randomUUID(), outcomes)),
                    executor.submit(() -> runDebit(start, reader.getId(), "race-b-" + UUID.randomUUID(), outcomes)));
            start.countDown();
            for (Future<?> future : futures) future.get(15, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
        assertEquals(1, outcomes.size());
        assertTrue(outcomes.getFirst() instanceof WalletException);
        assertEquals("insufficient_balance", ((WalletException) outcomes.getFirst()).getCode());
        var wallet = wallets.findByUserIdAndCurrencyId(reader.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(3L, wallet.getBalance());
        assertEquals(wallet.getBalance(), ledger.sumAmountByWalletId(wallet.getId()));
    }

    @Test
    void concurrentSameKeyProvisioningReturnsOneStableLedgerResult() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User recipient = createUser(UserRole.READER);
        String key = "concurrent-" + UUID.randomUUID();
        List<WalletDtos.OperationReceipt> results = concurrently(8,
                () -> credits.credit(recipient.getId(), admin.getUsername(),
                        creditRequest(5, key, WalletCreditReason.INTERNAL_TESTING, null)));

        assertEquals(1, results.stream().map(WalletDtos.OperationReceipt::ledgerEntryId).distinct().count());
        var wallet = wallets.findByUserIdAndCurrencyId(recipient.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(5L, wallet.getBalance());
        assertEquals(1L, ledger.countByWalletId(wallet.getId()));
        assertEquals(5L, ledger.sumAmountByWalletId(wallet.getId()));
    }

    private void runDebit(CountDownLatch start, Long userId, String key, List<Throwable> failures) {
        try {
            start.await();
            walletService.debit(userId, 7, key);
        } catch (Throwable failure) {
            synchronized (failures) { failures.add(failure); }
        }
    }

    private <T> List<T> concurrently(int workers, ThrowingSupplier<T> action) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(workers);
        CountDownLatch ready = new CountDownLatch(workers);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (int index = 0; index < workers; index++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out.");
                    return action.get();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            List<T> values = new ArrayList<>();
            for (Future<T> future : futures) values.add(future.get(20, TimeUnit.SECONDS));
            return values;
        } finally {
            executor.shutdownNow();
        }
    }

    private User createUser(UserRole role) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        User user = new User();
        user.setUsername("wallet_" + suffix.substring(0, 16));
        user.setEmail("wallet_" + suffix + "@example.test");
        user.setPasswordHash("not-a-real-password-hash");
        user.setRole(role);
        user.setEnabled(true);
        User saved = users.saveAndFlush(user);
        fixtureUserIds.add(saved.getId());
        return saved;
    }

    private WalletDtos.AdministrativeCreditRequest creditRequest(long amount, String key,
                                                                  WalletCreditReason reason, String note) {
        return new WalletDtos.AdministrativeCreditRequest(amount, key, reason, note);
    }

    private String findKeyForEntry(Long entryId) {
        return jdbc.queryForObject("SELECT idempotency_key FROM wallet_ledger_entries WHERE id = ?", String.class, entryId);
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> { T get() throws Exception; }
}
