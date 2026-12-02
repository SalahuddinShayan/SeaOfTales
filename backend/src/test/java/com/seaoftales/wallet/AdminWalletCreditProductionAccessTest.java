package com.seaoftales.wallet;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties = {
        "spring.profiles.active=prod",
        "spring.datasource.url=jdbc:h2:mem:wallet_admin_credit_prod_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AdminWalletCreditProductionAccessTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private JavaMailSender mailSender;

    @Test
    void authorizedAdminCanCreditInProductionProfile() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        User admin = save("admin_credit_prod_" + suffix.substring(0, 10), UserRole.ADMIN, suffix);
        User target = save("credit_target_prod_" + suffix.substring(0, 10), UserRole.READER, suffix + "t");
        String key = "admin-prod-" + suffix;

        mvc.perform(post("/api/admin/wallet-credits/users/{id}", target.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content("{\"amount\":12,\"idempotencyKey\":\"" + key
                                + "\",\"reason\":\"SUPPORT_ADJUSTMENT\"}"))
                .andExpect(status().isOk());

        assertEquals(12L, wallets.findByUserIdAndCurrencyId(target.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        WalletLedgerEntry entry = ledger.findByIdempotencyKey(key).orElseThrow();
        assertEquals(admin.getId(), entry.getActorUserId());

        jdbc.update("DELETE FROM wallet_ledger_entries WHERE user_id IN (?, ?) OR actor_user_id IN (?, ?)",
                admin.getId(), target.getId(), admin.getId(), target.getId());
        jdbc.update("DELETE FROM wallet_accounts WHERE user_id IN (?, ?)", admin.getId(), target.getId());
        jdbc.update("DELETE FROM users WHERE id IN (?, ?)", admin.getId(), target.getId());
    }

    private User save(String username, UserRole role, String suffix) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("not-a-real-password-hash-" + suffix);
        user.setRole(role);
        return users.saveAndFlush(user);
    }
}
