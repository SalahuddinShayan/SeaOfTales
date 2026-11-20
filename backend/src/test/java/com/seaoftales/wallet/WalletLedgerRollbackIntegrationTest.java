package com.seaoftales.wallet;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import com.seaoftales.wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wallet_rollback_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class WalletLedgerRollbackIntegrationTest {
    @Autowired private UserRepository users;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletService walletService;
    @Autowired private JdbcTemplate jdbc;

    @MockitoBean private WalletLedgerRepository ledger;

    @Test
    void failedLedgerInsertRollsBackTheWalletBalanceUpdate() {
        User user = new User();
        String suffix = UUID.randomUUID().toString().replace("-", "");
        user.setUsername("wallet_rollback_" + suffix.substring(0, 12));
        user.setEmail("rollback_" + suffix + "@example.test");
        user.setPasswordHash("not-a-real-password-hash");
        user.setRole(UserRole.READER);
        user = users.saveAndFlush(user);

        WalletAccount wallet = wallets.saveAndFlush(new WalletAccount(user.getId(), CurrencyId.PLATFORM_CREDIT));
        jdbc.update("UPDATE wallet_accounts SET balance = 20 WHERE id = ?", wallet.getId());

        when(ledger.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        doThrow(new DataIntegrityViolationException("simulated ledger insert failure"))
                .when(ledger).save(any());

        Long userId = user.getId();
        assertThrows(DataIntegrityViolationException.class,
                () -> walletService.debit(userId, 5, "ledger-failure-" + UUID.randomUUID()));

        assertEquals(20L, wallets.findByUserIdAndCurrencyId(userId, CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        jdbc.update("DELETE FROM wallet_accounts WHERE user_id = ?", userId);
        jdbc.update("DELETE FROM users WHERE id = ?", userId);
    }
}
