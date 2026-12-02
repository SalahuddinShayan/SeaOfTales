package com.seaoftales.security;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class SecurityCsrfIntegrationTest {
    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final String CSRF_HEADER = "X-XSRF-TOKEN";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void csrfTokenCanBeInitializedThroughTheApiProxyRoute() throws Exception {
        MvcResult result = mvc.perform(get("/api/auth/csrf")).andExpect(status().isNoContent()).andReturn();

        Cookie cookie = csrfCookie(result);
        assertNotNull(cookie);
        assertFalse(cookie.isHttpOnly());
        assertEquals("/", cookie.getPath());
        assertNotNull(cookie.getValue());
        assertFalse(cookie.getValue().isBlank());
    }

    @Test
    void unsafeRequestsRequireValidCsrfTokenIncludingPublicAuthMutations() throws Exception {
        mvc.perform(post("/api/auth/verify-otp").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.test\",\"code\":\"000000\"}"))
                .andExpect(status().isForbidden());

        Cookie token = csrfCookie(mvc.perform(get("/api/auth/csrf")).andReturn());
        mvc.perform(post("/api/auth/verify-otp").cookie(token).header(CSRF_HEADER, "invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.test\",\"code\":\"000000\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/auth/verify-otp").cookie(token).header(CSRF_HEADER, token.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.test\",\"code\":\"000000\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void authenticatedMutationsAlsoRequireCsrfAndValidTokenPassesCsrfFilter() throws Exception {
        mvc.perform(post("/api/library/novels/999999").with(user("csrf-reader").roles("READER")))
                .andExpect(status().isForbidden());

        Cookie token = csrfCookie(mvc.perform(get("/api/auth/csrf")).andReturn());
        int status = mvc.perform(post("/api/library/novels/999999")
                        .with(user("csrf-reader").roles("READER"))
                        .cookie(token).header(CSRF_HEADER, token.getValue()))
                .andReturn().getResponse().getStatus();
        assertNotEquals(403, status, "valid CSRF must pass the filter before normal request handling");
    }

    @Test
    void safeRequestsDoNotRequireCsrfAndExistingAdminAuthorizationRemains() throws Exception {
        mvc.perform(get("/api/identity/options")).andExpect(status().isOk());
        mvc.perform(get("/api/terminology").with(user("csrf-reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/terminology").with(user("csrf-admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void loginMutationRequiresCsrfAndValidTokenReachesAuthentication() throws Exception {
        String username = "csrf_login_" + System.nanoTime();
        User account = new User();
        account.setUsername(username);
        account.setEmail(username + "@example.test");
        account.setPasswordHash(passwordEncoder.encode("correct-password"));
        account.setRole(UserRole.READER);
        users.saveAndFlush(account);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"wrong\"}"))
                .andExpect(status().isForbidden());

        Cookie token = csrfCookie(mvc.perform(get("/api/auth/csrf")).andReturn());
        mvc.perform(post("/api/auth/login").cookie(token).header(CSRF_HEADER, token.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        MvcResult login = mvc.perform(post("/api/auth/login").cookie(token).header(CSRF_HEADER, token.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"correct-password\"}"))
                .andExpect(status().isOk()).andReturn();
        Cookie cleared = csrfCookie(login);
        assertNotNull(cleared);
        assertEquals(0, cleared.getMaxAge(), "successful login clears the pre-authentication token");
        Cookie refreshed = csrfCookie(mvc.perform(get("/api/auth/csrf")).andReturn());
        assertNotNull(refreshed);
        assertNotEquals(token.getValue(), refreshed.getValue());
    }

    @Test
    void logoutRequiresCsrfAndClearsToken() throws Exception {
        mvc.perform(post("/api/auth/logout").with(user("csrf-reader").roles("READER")))
                .andExpect(status().isForbidden());

        Cookie token = csrfCookie(mvc.perform(get("/api/auth/csrf")).andReturn());
        MvcResult logout = mvc.perform(post("/api/auth/logout").with(user("csrf-reader").roles("READER"))
                        .cookie(token).header(CSRF_HEADER, token.getValue()))
                .andExpect(status().isNoContent()).andReturn();
        Cookie cleared = csrfCookie(logout);
        assertNotNull(cleared);
        assertEquals(0, cleared.getMaxAge());
    }

    private Cookie csrfCookie(MvcResult result) {
        return responseCookie(result, CSRF_COOKIE);
    }

    private Cookie responseCookie(MvcResult result, String name) {
        if (result.getResponse().getCookies() == null) return null;
        for (Cookie cookie : result.getResponse().getCookies()) {
            if (name.equals(cookie.getName())) return cookie;
        }
        return null;
    }
}
