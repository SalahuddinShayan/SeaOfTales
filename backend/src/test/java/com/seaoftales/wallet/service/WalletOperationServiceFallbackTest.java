package com.seaoftales.wallet.service;

import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataIntegrityViolationException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletOperationServiceFallbackTest {
    @Mock private WalletMutationTransaction transaction;
    @Mock private WalletLedgerQueryService ledger;
    @Mock private WalletAccountRepository wallets;
    @InjectMocks private WalletOperationService operations;

    @Test
    void exactOperationAfterUniqueKeyRaceReturnsTheOriginalReceipt() {
        WalletLedgerEntry previous = entry(71L, 42L, 42L, -5L, WalletTransactionType.INTERNAL_DEBIT);
        WalletAccount requestedWallet = wallet(71L);
        when(transaction.apply(42L, 42L, 5L, "retry-key", WalletTransactionType.INTERNAL_DEBIT, null, null))
                .thenThrow(new DataIntegrityViolationException("simulated unique-key race"));
        when(ledger.findByKey("retry-key")).thenReturn(Optional.of(previous));
        when(wallets.findByUserIdAndCurrencyId(42L, CurrencyId.PLATFORM_CREDIT))
                .thenReturn(Optional.of(requestedWallet));

        WalletDtos.OperationReceipt receipt = operations.debit(42L, 5L, "retry-key");

        assertEquals(previous.getId(), receipt.ledgerEntryId());
        assertEquals(-5L, receipt.amount());
        assertEquals(95L, receipt.resultingBalance());
        verify(wallets).findByUserIdAndCurrencyId(42L, CurrencyId.PLATFORM_CREDIT);
    }

    @Test
    void fallbackRejectsLedgerEntryFromAnotherWalletEvenWhenOtherFieldsMatch() {
        WalletLedgerEntry previous = entry(999L, 42L, 42L, -5L, WalletTransactionType.INTERNAL_DEBIT);
        WalletAccount requestedWallet = wallet(71L);
        when(transaction.apply(42L, 42L, 5L, "retry-key", WalletTransactionType.INTERNAL_DEBIT, null, null))
                .thenThrow(new DataIntegrityViolationException("simulated unique-key race"));
        when(ledger.findByKey("retry-key")).thenReturn(Optional.of(previous));
        when(wallets.findByUserIdAndCurrencyId(42L, CurrencyId.PLATFORM_CREDIT))
                .thenReturn(Optional.of(requestedWallet));

        WalletException conflict = assertThrows(WalletException.class,
                () -> operations.debit(42L, 5L, "retry-key"));

        assertEquals("idempotency_conflict", conflict.getCode());
    }

    @Test
    void fallbackRejectsDifferentAmountActorAndOperationType() {
        WalletLedgerEntry differentAmount = entry(71L, 42L, 42L, -6L, WalletTransactionType.INTERNAL_DEBIT);
        assertFallbackConflict(differentAmount, 42L, 5L, WalletTransactionType.INTERNAL_DEBIT);

        WalletLedgerEntry differentActor = entry(71L, 42L, 7L, -5L, WalletTransactionType.INTERNAL_DEBIT);
        assertFallbackConflict(differentActor, 42L, 5L, WalletTransactionType.INTERNAL_DEBIT);

        WalletLedgerEntry differentType = entry(71L, 42L, 42L, 5L,
                WalletTransactionType.DEVELOPMENT_PROVISIONING_CREDIT);
        assertFallbackConflict(differentType, 42L, 5L, WalletTransactionType.INTERNAL_DEBIT);
    }

    @Test
    void fallbackRejectsAdministrativeCreditWithDifferentReason() {
        WalletLedgerEntry previous = new WalletLedgerEntry(71L, 42L, CurrencyId.PLATFORM_CREDIT, 5L,
                95L, WalletTransactionType.ADMINISTRATIVE_CREDIT, "retry-key", 7L,
                WalletCreditReason.PROMOTIONAL_EVENT, "Event credit");
        WalletAccount requestedWallet = wallet(71L);
        when(transaction.apply(42L, 7L, 5L, "retry-key", WalletTransactionType.ADMINISTRATIVE_CREDIT,
                WalletCreditReason.SUPPORT_ADJUSTMENT, "Event credit"))
                .thenThrow(new DataIntegrityViolationException("simulated unique-key race"));
        when(ledger.findByKey("retry-key")).thenReturn(Optional.of(previous));
        when(wallets.findByUserIdAndCurrencyId(42L, CurrencyId.PLATFORM_CREDIT))
                .thenReturn(Optional.of(requestedWallet));

        WalletException conflict = assertThrows(WalletException.class,
                () -> operations.administrativeCredit(42L, 7L, 5L, "retry-key",
                        WalletCreditReason.SUPPORT_ADJUSTMENT, "Event credit"));

        assertEquals("idempotency_conflict", conflict.getCode());
    }

    private void assertFallbackConflict(WalletLedgerEntry previous, Long userId, long amount,
                                        WalletTransactionType requestedType) {
        org.mockito.Mockito.reset(transaction, ledger, wallets);
        WalletAccount requestedWallet = wallet(71L);
        when(transaction.apply(userId, userId, amount, "retry-key", requestedType, null, null))
                .thenThrow(new DataIntegrityViolationException("simulated unique-key race"));
        when(ledger.findByKey("retry-key")).thenReturn(Optional.of(previous));
        when(wallets.findByUserIdAndCurrencyId(userId, CurrencyId.PLATFORM_CREDIT))
                .thenReturn(Optional.of(requestedWallet));

        WalletException conflict = assertThrows(WalletException.class,
                () -> operations.debit(userId, amount, "retry-key"));
        assertEquals("idempotency_conflict", conflict.getCode());
    }

    private WalletLedgerEntry entry(Long walletId, Long userId, Long actorId, long signedAmount,
                                    WalletTransactionType type) {
        WalletLedgerEntry entry = new WalletLedgerEntry(walletId, userId, CurrencyId.PLATFORM_CREDIT,
                signedAmount, 95L, type, "retry-key", actorId);
        try {
            var id = WalletLedgerEntry.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(entry, 500L);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
        return entry;
    }

    private WalletAccount wallet(Long id) {
        WalletAccount wallet = mock(WalletAccount.class);
        when(wallet.getId()).thenReturn(id);
        return wallet;
    }
}
