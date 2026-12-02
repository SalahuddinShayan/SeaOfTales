package com.seaoftales.knowledge;

import com.seaoftales.knowledge.dto.TerminologyUpdateRequest;
import com.seaoftales.knowledge.entity.Terminology;
import com.seaoftales.knowledge.service.TerminologyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
class TerminologyUpdateAuthorizationTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private TerminologyService terminologyService;

    @Test
    void anonymousCannotUpdateTerminology() throws Exception {
        mvc.perform(updateRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(terminologyService);
    }

    @Test
    void anonymousCannotListCreateOrLoadTerminologyOptions() throws Exception {
        mvc.perform(get("/api/terminology")).andExpect(status().isForbidden());
        mvc.perform(get("/api/terminology/options")).andExpect(status().isForbidden());
        mvc.perform(createRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(terminologyService);
    }

    @Test
    @WithMockUser(roles = "READER")
    void nonAdminCannotUpdateTerminology() throws Exception {
        mvc.perform(updateRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(terminologyService);
    }

    @Test
    @WithMockUser(roles = "READER")
    void nonAdminCannotListCreateOrLoadTerminologyOptions() throws Exception {
        mvc.perform(get("/api/terminology")).andExpect(status().isForbidden());
        mvc.perform(get("/api/terminology/options")).andExpect(status().isForbidden());
        mvc.perform(createRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(terminologyService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateTerminology() throws Exception {
        when(terminologyService.update(eq(9L), any(TerminologyUpdateRequest.class))).thenReturn(new Terminology());
        mvc.perform(updateRequest()).andExpect(status().isOk());
        verify(terminologyService).update(eq(9L), any(TerminologyUpdateRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanListCreateAndLoadTerminologyOptions() throws Exception {
        when(terminologyService.getAll()).thenReturn(java.util.List.of());
        when(terminologyService.create(any(Terminology.class))).thenReturn(new Terminology());
        mvc.perform(get("/api/terminology")).andExpect(status().isOk());
        mvc.perform(get("/api/terminology/options")).andExpect(status().isOk());
        mvc.perform(createRequest()).andExpect(status().isCreated());
        verify(terminologyService).getAll();
        verify(terminologyService).create(any(Terminology.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidUpdateReturnsBadRequest() throws Exception {
        when(terminologyService.update(eq(9L), any(TerminologyUpdateRequest.class)))
                .thenThrow(new IllegalArgumentException("Source term is required."));
        mvc.perform(updateRequest()).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownEntryReturnsNotFound() throws Exception {
        when(terminologyService.update(eq(9L), any(TerminologyUpdateRequest.class)))
                .thenThrow(new NoSuchElementException("Terminology entry not found."));
        mvc.perform(updateRequest()).andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder updateRequest() {
        return put("/api/terminology/9")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"scope":"LANGUAGE","language":"JAPANESE","novelId":null,
                         "sourceTerm":"Source","translatedTerm":"Translated","type":"OTHER",
                         "nameStyle":null,"gender":null,"notes":null,"enabled":true}
                        """);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder createRequest() {
        return post("/api/terminology").contentType(MediaType.APPLICATION_JSON)
                .with(csrf())
                .content("""
                        {"scope":"LANGUAGE","language":"JAPANESE","novelId":null,
                         "sourceTerm":"Source","translatedTerm":"Translated","type":"OTHER",
                         "nameStyle":null,"gender":null,"notes":null,"enabled":true}
                        """);
    }
}
