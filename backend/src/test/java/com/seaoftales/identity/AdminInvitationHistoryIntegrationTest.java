package com.seaoftales.identity;

import com.seaoftales.content.enums.Language;
import com.seaoftales.identity.entity.Invitation;
import com.seaoftales.identity.entity.PendingRegistration;
import com.seaoftales.identity.enums.InvitationType;
import com.seaoftales.identity.enums.PendingRegistrationType;
import com.seaoftales.identity.repository.InvitationRepository;
import com.seaoftales.identity.repository.PendingRegistrationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminInvitationHistoryIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private InvitationRepository invitations;
    @Autowired private PendingRegistrationRepository pendingRegistrations;

    @Test
    void historyDerivesUsedExpiredAndAvailableStatusesAndSafeRegistrationContext() throws Exception {
        String suffix = suffix();
        Invitation used = invitation("used_" + suffix, Instant.now().plusSeconds(3600));
        used.setUsed(true);
        used.setUsedAt(Instant.now());
        invitations.save(used);
        Invitation expired = invitation("expired_" + suffix, Instant.now().minusSeconds(1));
        invitations.save(expired);
        Invitation available = invitation("available_" + suffix, Instant.now().plusSeconds(3600));
        pendingRegistrations.save(pending(available.getId(), false));
        pendingRegistrations.save(pending(expired.getId(), true));

        mvc.perform(get("/api/admin/invitations").with(user("invitation_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + used.getId() + ")].status").value("USED"))
                .andExpect(jsonPath("$.content[?(@.id == " + used.getId() + ")].usedAt").exists())
                .andExpect(jsonPath("$.content[?(@.id == " + expired.getId() + ")].status").value("EXPIRED"))
                .andExpect(jsonPath("$.content[?(@.id == " + expired.getId() + ")].registrationStarted").value(false))
                .andExpect(jsonPath("$.content[?(@.id == " + available.getId() + ")].status").value("AVAILABLE_PENDING"))
                .andExpect(jsonPath("$.content[?(@.id == " + available.getId() + ")].registrationStarted").value(true))
                .andExpect(jsonPath("$.content[?(@.id == " + available.getId() + ")].recipientEmail")
                        .value("available_" + suffix + "@example.com"))
                .andExpect(jsonPath("$.content[?(@.id == " + available.getId() + ")].tokenHash").doesNotExist())
                .andExpect(jsonPath("$.content[?(@.id == " + available.getId() + ")].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[?(@.id == " + available.getId() + ")].otpHash").doesNotExist());
    }

    @Test
    void historyIsPaginatedAndUnrelatedPendingRegistrationDoesNotMarkInvitationStarted() throws Exception {
        String suffix = suffix();
        Invitation first = invitation("first_" + suffix, Instant.now().plusSeconds(3600));
        Invitation second = invitation("second_" + suffix, Instant.now().plusSeconds(3600));
        Invitation third = invitation("third_" + suffix, Instant.now().plusSeconds(3600));
        pendingRegistrations.save(pending(second.getId(), true));
        pendingRegistrations.save(pending(third.getId(), false));

        mvc.perform(get("/api/admin/invitations").with(user("invitation_admin").roles("ADMIN"))
                        .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[?(@.id == " + second.getId() + ")].registrationStarted").value(false))
                .andExpect(jsonPath("$.content[?(@.id == " + third.getId() + ")].registrationStarted").value(true));

        mvc.perform(get("/api/admin/invitations").with(user("invitation_admin").roles("ADMIN"))
                        .param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(first.getId()))
                .andExpect(jsonPath("$.content[0].registrationStarted").value(false));
    }

    @Test
    void historyRejectsNonAdminAndInvalidPageArguments() throws Exception {
        mvc.perform(get("/api/admin/invitations").with(user("invitation_reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/invitations").with(user("invitation_admin").roles("ADMIN"))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    private Invitation invitation(String emailPrefix, Instant expiresAt) {
        Invitation invitation = new Invitation();
        invitation.setTokenHash("token-hash-" + emailPrefix);
        invitation.setType(InvitationType.AUTHOR);
        invitation.setRecipientEmail(emailPrefix + "@example.com");
        invitation.setPreferredLanguage(Language.ENGLISH);
        invitation.setCreatedAt(Instant.now());
        invitation.setExpiresAt(expiresAt);
        return invitations.saveAndFlush(invitation);
    }

    private PendingRegistration pending(Long invitationId, boolean consumed) {
        PendingRegistration registration = new PendingRegistration();
        String username = "pending_" + suffix();
        registration.setUsername(username);
        registration.setEmail(username + "@example.com");
        registration.setPasswordHash("must-not-be-returned");
        registration.setType(PendingRegistrationType.AUTHOR);
        registration.setInvitationId(invitationId);
        registration.setExpiresAt(Instant.now().plusSeconds(1800));
        registration.setConsumed(consumed);
        return pendingRegistrations.saveAndFlush(registration);
    }

    private String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }
}
