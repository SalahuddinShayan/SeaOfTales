package com.seaoftales.content;

import com.seaoftales.content.dto.PearlGiftDtos;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.content.service.PearlGiftService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;
import java.util.UUID;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pearl_gift_rollback_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PearlGiftRollbackIntegrationTest {
    @Autowired private UserRepository users;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private PearlGiftService giftService;

    @MockitoBean private PearlGiftRepository gifts;

    @Test
    void giftPersistenceFailureRollsBackTheWalletDebit() {
        User admin = createUser(UserRole.ADMIN);
        User sender = createUser(UserRole.READER);
        User author = createUser(UserRole.AUTHOR);
        credits.credit(sender.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                250, "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, "Rollback test funds"));
        String key = "rollback-" + UUID.randomUUID();
        when(gifts.findBySenderUserIdAndIdempotencyKey(sender.getId(), key)).thenReturn(Optional.empty());
        doThrow(new IllegalStateException("simulated gift persistence failure"))
                .when(gifts).saveAndFlush(any(PearlGift.class));

        assertThrows(IllegalStateException.class, () -> giftService.gift(sender.getUsername(),
                new PearlGiftDtos.GiftRequest(PearlGiftSourceType.AUTHOR_PROFILE, BigDecimal.valueOf(2),
                        author.getUsername(), null, null), key));

        assertEquals(250, wallets.findByUserIdAndCurrencyId(sender.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(1, ledger.countByWalletId(wallets.findByUserIdAndCurrencyId(
                sender.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow().getId()));
    }

    private User createUser(UserRole role) {
        String username = "pearl_rollback_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-password-hash");
        user.setRole(role);
        user.setEnabled(true);
        return users.saveAndFlush(user);
    }
}
