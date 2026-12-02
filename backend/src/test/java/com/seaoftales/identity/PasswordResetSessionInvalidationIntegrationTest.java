package com.seaoftales.identity;

import com.seaoftales.identity.entity.EmailOtp;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.OtpPurpose;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.EmailOtpRepository;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.identity.service.IdentityService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class PasswordResetSessionInvalidationIntegrationTest {
    private static final String OLD_PASSWORD = "old-password-123";
    private static final String NEW_PASSWORD = "new-password-456";
    private static final String RESET_CODE = "624183";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private EmailOtpRepository otps;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SessionRegistry sessionRegistry;

    private final List<MockHttpSession> sessions = new ArrayList<>();

    @AfterEach
    void invalidateTestSessions() {
        sessions.forEach(this::invalidateQuietly);
    }

    @Test
    void successfulResetExpiresEverySessionForThatAccountOnlyAndAllowsNewPasswordLogin() throws Exception {
        User account = createUser("reset_reader");
        User otherAccount = createUser("other_reader");

        MockHttpSession firstSession = login(account.getUsername(), OLD_PASSWORD);
        MockHttpSession secondSession = login(account.getUsername(), OLD_PASSWORD);
        MockHttpSession otherSession = login(otherAccount.getUsername(), OLD_PASSWORD);

        assertEquals(2, sessionRegistry.getAllSessions(account.getUsername(), false).size());
        assertMe(firstSession, 200);
        assertMe(secondSession, 200);
        assertMe(otherSession, 200);

        saveOtp(account, RESET_CODE, Instant.now().plusSeconds(600), false);
        mvc.perform(post("/api/auth/reset-password").with(csrf())
                        .contentType("application/json")
                        .content(resetBody(account.getUsername(), RESET_CODE, NEW_PASSWORD)))
                .andExpect(status().isNoContent());

        assertMe(firstSession, 401);
        assertMe(secondSession, 401);
        assertMe(otherSession, 200);

        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                        .content(loginBody(account.getUsername(), OLD_PASSWORD)))
                .andExpect(status().isUnauthorized());

        MockHttpSession newSession = login(account.getUsername(), NEW_PASSWORD);
        assertMe(newSession, 200);
    }

    @Test
    void unsuccessfulResetAttemptsLeaveExistingSessionAndPasswordUnchanged() throws Exception {
        User account = createUser("reset_fail");
        MockHttpSession existingSession = login(account.getUsername(), OLD_PASSWORD);
        String previousPasswordHash = users.findById(account.getId()).orElseThrow().getPasswordHash();

        saveOtp(account, RESET_CODE, Instant.now().plusSeconds(600), false);
        mvc.perform(post("/api/auth/reset-password").with(csrf())
                        .contentType("application/json")
                        .content(resetBody(account.getUsername(), "000000", NEW_PASSWORD)))
                .andExpect(status().isBadRequest());
        assertResetUnchanged(account, previousPasswordHash, existingSession);

        saveOtp(account, RESET_CODE, Instant.now().minusSeconds(1), false);
        mvc.perform(post("/api/auth/reset-password").with(csrf())
                        .contentType("application/json")
                        .content(resetBody(account.getUsername(), RESET_CODE, NEW_PASSWORD)))
                .andExpect(status().isBadRequest());
        assertResetUnchanged(account, previousPasswordHash, existingSession);

        otps.findAll().stream()
                .filter(otp -> otp.getEmail().equals(account.getEmail()) && otp.getPurpose() == OtpPurpose.PASSWORD_RESET)
                .forEach(otp -> { otp.setUsed(true); otps.save(otp); });
        saveOtp(account, RESET_CODE, Instant.now().plusSeconds(600), true);
        mvc.perform(post("/api/auth/reset-password").with(csrf())
                        .contentType("application/json")
                        .content(resetBody(account.getUsername(), RESET_CODE, NEW_PASSWORD)))
                .andExpect(status().isBadRequest());
        assertResetUnchanged(account, previousPasswordHash, existingSession);

        mvc.perform(post("/api/auth/reset-password").with(csrf())
                        .contentType("application/json")
                        .content(resetBody(account.getUsername(), RESET_CODE, "short")))
                .andExpect(status().isBadRequest());
        assertResetUnchanged(account, previousPasswordHash, existingSession);
    }

    private User createUser(String prefix) {
        String username = prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash(passwordEncoder.encode(OLD_PASSWORD));
        user.setRole(UserRole.READER);
        user.setEnabled(true);
        return users.saveAndFlush(user);
    }

    private MockHttpSession login(String username, String password) throws Exception {
        var result = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                        .content(loginBody(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        HttpSession session = result.getRequest().getSession(false);
        assertNotNull(session, "successful login must establish a servlet session");
        assertInstanceOf(MockHttpSession.class, session);
        MockHttpSession mockSession = (MockHttpSession) session;
        sessions.add(mockSession);
        return mockSession;
    }

    private void assertMe(MockHttpSession session, int expectedStatus) throws Exception {
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().is(expectedStatus));
    }

    private void assertResetUnchanged(User account, String originalPasswordHash, MockHttpSession session) throws Exception {
        assertEquals(originalPasswordHash, users.findById(account.getId()).orElseThrow().getPasswordHash());
        assertMe(session, 200);
        assertTrue(passwordEncoder.matches(OLD_PASSWORD, users.findById(account.getId()).orElseThrow().getPasswordHash()));
    }

    private void saveOtp(User account, String code, Instant expiresAt, boolean used) {
        EmailOtp otp = new EmailOtp();
        otp.setEmail(account.getEmail());
        otp.setPurpose(OtpPurpose.PASSWORD_RESET);
        otp.setCodeHash(IdentityService.hash(code));
        otp.setCreatedAt(Instant.now().plusSeconds(otps.count() + 1));
        otp.setExpiresAt(expiresAt);
        otp.setUsed(used);
        otps.saveAndFlush(otp);
    }

    private String loginBody(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private String resetBody(String identifier, String code, String newPassword) {
        return "{\"identifier\":\"" + identifier + "\",\"code\":\"" + code
                + "\",\"newPassword\":\"" + newPassword + "\"}";
    }

    private void invalidateQuietly(MockHttpSession session) {
        try {
            session.invalidate();
        } catch (IllegalStateException ignored) {
            // The concurrent-session filter already invalidated it.
        }
    }
}
