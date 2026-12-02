package com.seaoftales.wallet;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties = {
        "spring.profiles.active=dev",
        "spring.datasource.url=jdbc:h2:mem:wallet_dev_provision_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AdminWalletCreditAccessTest {
    @Autowired private UserRepository users;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private JavaMailSender mailSender;

    @Test
    void developmentProfileAllowsOnlyAdministratorsAndRecordsReasonedCredit() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        User admin = saveUser("devadmin_" + suffix.substring(0, 10), UserRole.ADMIN, suffix);
        User reader = saveUser("devreader_" + suffix.substring(0, 10), UserRole.READER, suffix + "r");
        String key = "dev-seed-" + suffix;

        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", reader.getId()).with(csrf())
                        .with(user(reader.getUsername()).roles("READER"))
                        .contentType("application/json")
                        .content(requestBody(10, key, "INTERNAL_TESTING", null)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", reader.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content(requestBody(10, key, "INTERNAL_TESTING", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(10))
                .andExpect(jsonPath("$.resultingBalance").value(10));

        mvc.perform(get("/api/admin/wallet-credits/users/search")
                        .queryParam("query", reader.getUsername())
                        .with(user(admin.getUsername()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(reader.getId()))
                .andExpect(jsonPath("$[0].username").value(reader.getUsername()))
                .andExpect(jsonPath("$[0].email").value(reader.getEmail()))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
        mvc.perform(get("/api/admin/wallet-credits/users/search")
                        .queryParam("query", admin.getUsername())
                        .with(user(admin.getUsername()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/api/admin/wallet-credits/users/{userId}", reader.getId())
                        .with(user(admin.getUsername()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(10))
                .andExpect(jsonPath("$.ledger[0].amount").value(10))
                .andExpect(jsonPath("$.ledger[0].creditReason").value("INTERNAL_TESTING"));
        mvc.perform(get("/api/admin/wallet-credits/users/search")
                        .queryParam("query", reader.getUsername())
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isForbidden());

        var wallet = wallets.findByUserIdAndCurrencyId(reader.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(10L, wallet.getBalance());
        var entry = ledger.findByIdempotencyKey(key).orElseThrow();
        assertEquals(WalletTransactionType.ADMINISTRATIVE_CREDIT, entry.getTransactionType());
        assertEquals(admin.getId(), entry.getActorUserId());
        assertEquals(WalletCreditReason.INTERNAL_TESTING, entry.getCreditReason());

        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", reader.getId()).with(csrf())
                        .contentType("application/json").content(requestBody(1, "anon", "OTHER", "Testing credit")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", admin.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content(requestBody(1, "self-credit-" + suffix, "INTERNAL_TESTING", null)))
                .andExpect(status().isBadRequest());

        jdbc.update("DELETE FROM wallet_ledger_entries WHERE user_id IN (?, ?) OR actor_user_id IN (?, ?)",
                admin.getId(), reader.getId(), admin.getId(), reader.getId());
        jdbc.update("DELETE FROM wallet_accounts WHERE user_id IN (?, ?)", admin.getId(), reader.getId());
        jdbc.update("DELETE FROM users WHERE id IN (?, ?)", admin.getId(), reader.getId());
    }

    @Test
    void invalidCreditRequestsAndOtherReasonWithoutNoteAreRejected() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        User admin = saveUser("creditadmin_" + suffix.substring(0, 10), UserRole.ADMIN, suffix);
        User target = saveUser("credittarget_" + suffix.substring(0, 10), UserRole.READER, suffix + "r");

        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", target.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json").content(requestBody(0, "zero-credit", "OTHER", "Valid explanation")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", target.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json").content(requestBody(1, "missing-other-note", "OTHER", null)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", target.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content("{\"amount\":1,\"idempotencyKey\":\"invalid-reason\",\"reason\":\"NOT_A_REASON\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", target.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content("{\"amount\":1,\"reason\":\"INTERNAL_TESTING\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/wallet-credits/users/{userId}", target.getId()).with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content("{\"amount\":1,\"idempotencyKey\":\"missing-reason\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/wallet-credits/users/999999999").with(csrf())
                        .with(user(admin.getUsername()).roles("ADMIN"))
                        .contentType("application/json")
                        .content(requestBody(1, "missing-user", "INTERNAL_TESTING", null)))
                .andExpect(status().isNotFound());

        jdbc.update("DELETE FROM wallet_ledger_entries WHERE user_id IN (?, ?) OR actor_user_id IN (?, ?)",
                admin.getId(), target.getId(), admin.getId(), target.getId());
        jdbc.update("DELETE FROM wallet_accounts WHERE user_id IN (?, ?)", admin.getId(), target.getId());
        jdbc.update("DELETE FROM users WHERE id IN (?, ?)", admin.getId(), target.getId());
    }

    private User saveUser(String username, UserRole role, String suffix) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("not-a-real-password-hash-" + suffix);
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    private String requestBody(long amount, String key, String reason, String note) {
        String noteProperty = note == null ? "" : ",\"note\":\"" + note + "\"";
        return "{\"amount\":" + amount + ",\"idempotencyKey\":\"" + key
                + "\",\"reason\":\"" + reason + "\"" + noteProperty + "}";
    }
}
