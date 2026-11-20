package com.seaoftales.wallet.service;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataIntegrityViolationException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletMutationTransactionTest {
    @Mock private UserRepository users;
    @Mock private WalletAccountRepository wallets;
    @Mock private WalletLedgerRepository ledger;
    @Mock private EntityManager entityManager;

    @InjectMocks private WalletMutationTransaction transaction;

    @Test
    void failedWalletUpdateDoesNotAttemptToAppendALedgerEntry() {
        User user = org.mockito.Mockito.mock(User.class);
        when(user.getId()).thenReturn(12L);
        WalletAccount wallet = org.mockito.Mockito.mock(WalletAccount.class);
        when(wallet.getId()).thenReturn(120L);
        when(wallet.getBalance()).thenReturn(30L);
        when(wallet.getVersion()).thenReturn(0L);
        when(users.findByIdForUpdate(12L)).thenReturn(Optional.of(user));
        when(users.existsById(12L)).thenReturn(true);
        when(wallets.findByUserAndCurrencyForUpdate(12L, CurrencyId.PLATFORM_CREDIT)).thenReturn(Optional.of(wallet));
        when(ledger.findByIdempotencyKey("balance-failure")).thenReturn(Optional.empty());
        doThrow(new DataIntegrityViolationException("simulated wallet update failure"))
                .when(wallets).updateBalance(org.mockito.ArgumentMatchers.eq(120L), org.mockito.ArgumentMatchers.eq(0L),
                        org.mockito.ArgumentMatchers.eq(25L), org.mockito.ArgumentMatchers.any());

        assertThrows(DataIntegrityViolationException.class,
                () -> transaction.apply(12L, 12L, 5, "balance-failure", WalletTransactionType.INTERNAL_DEBIT,
                        null, null));

        verify(ledger, never()).save(any());
    }
}
