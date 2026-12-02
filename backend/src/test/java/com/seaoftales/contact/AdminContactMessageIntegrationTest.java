package com.seaoftales.contact;

import com.seaoftales.contact.entity.ContactMessage;
import com.seaoftales.contact.enums.ContactMessageStatus;
import com.seaoftales.contact.repository.ContactMessageRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminContactMessageIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ContactMessageRepository messages;

    @Test
    void defaultListRemainsUnfilteredAndPaginatesNewestFirst() throws Exception {
        save(ContactMessageStatus.NEW, "First");
        ContactMessage second = save(ContactMessageStatus.RESOLVED, "Second");
        save(ContactMessageStatus.SPAM, "Third");

        mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                        .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].subject").value("Third"))
                .andExpect(jsonPath("$.content[1].id").value(second.getId()));

        mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                        .param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content[0].subject").value("First"));
    }

    @Test
    void statusFilterSupportsEveryStatusAndFilteredPagination() throws Exception {
        save(ContactMessageStatus.NEW, "New one");
        save(ContactMessageStatus.NEW, "New two");
        save(ContactMessageStatus.IN_PROGRESS, "In progress");
        save(ContactMessageStatus.RESOLVED, "Resolved");
        save(ContactMessageStatus.SPAM, "Spam");

        for (ContactMessageStatus filter : ContactMessageStatus.values()) {
            mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                            .param("status", filter.name()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(filter == ContactMessageStatus.NEW ? 2 : 1))
                    .andExpect(jsonPath("$.content[*].status").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(filter.name()))));
        }

        mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                        .param("status", "NEW").param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void invalidStatusAndPaginationAreRejectedAndDetailStatusUpdateRemainAvailable() throws Exception {
        ContactMessage message = save(ContactMessageStatus.NEW, "Preserved workflow");

        mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                        .param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/contact-messages").with(user("contact_admin").roles("ADMIN"))
                        .param("status", "NEW").param("page", "3").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));

        mvc.perform(get("/api/admin/contact-messages/{id}", message.getId()).with(user("contact_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Message body"));
        mvc.perform(patch("/api/admin/contact-messages/{id}/status", message.getId()).with(csrf())
                        .with(user("contact_admin").roles("ADMIN")).contentType(APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    private ContactMessage save(ContactMessageStatus status, String subject) {
        ContactMessage message = new ContactMessage();
        message.setName("Inbox test");
        message.setEmail("inbox@example.test");
        message.setSubject(subject);
        message.setMessage("Message body");
        message.setStatus(status);
        return messages.saveAndFlush(message);
    }
}
