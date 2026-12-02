package com.seaoftales.knowledge;

import com.seaoftales.knowledge.dto.PromptInstructionUpdateRequest;
import com.seaoftales.knowledge.entity.PromptInstruction;
import com.seaoftales.knowledge.service.PromptInstructionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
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
class PromptInstructionUpdateAuthorizationTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private PromptInstructionService service;

    @Test
    void anonymousCannotUseTheNewUpdateEndpoint() throws Exception {
        mvc.perform(updateRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void anonymousCannotListOrCreateInstructions() throws Exception {
        mvc.perform(get("/api/prompt-instructions")).andExpect(status().isForbidden());
        mvc.perform(createRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "READER")
    void nonAdminCannotUseTheNewUpdateEndpoint() throws Exception {
        mvc.perform(updateRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "READER")
    void nonAdminCannotListOrCreateInstructions() throws Exception {
        mvc.perform(get("/api/prompt-instructions")).andExpect(status().isForbidden());
        mvc.perform(createRequest()).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateAnInstruction() throws Exception {
        when(service.update(eq(8L), any(PromptInstructionUpdateRequest.class))).thenReturn(new PromptInstruction());
        mvc.perform(updateRequest()).andExpect(status().isOk());
        verify(service).update(eq(8L), any(PromptInstructionUpdateRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownIdReturnsNotFoundAndInvalidInputReturnsBadRequest() throws Exception {
        when(service.update(eq(8L), any(PromptInstructionUpdateRequest.class)))
                .thenThrow(new NoSuchElementException("Prompt instruction not found."));
        mvc.perform(updateRequest()).andExpect(status().isNotFound());

        reset(service);
        when(service.update(eq(8L), any(PromptInstructionUpdateRequest.class)))
                .thenThrow(new IllegalArgumentException("Priority must be zero or greater."));
        mvc.perform(updateRequest()).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanListCreateAndUpdateInstructions() throws Exception {
        when(service.getAll()).thenReturn(List.of());
        when(service.create(any(PromptInstruction.class))).thenReturn(new PromptInstruction());
        mvc.perform(get("/api/prompt-instructions")).andExpect(status().isOk());
        mvc.perform(createRequest()).andExpect(status().isCreated());
        verify(service).getAll();
        verify(service).create(any(PromptInstruction.class));
        when(service.update(eq(8L), any(PromptInstructionUpdateRequest.class))).thenReturn(new PromptInstruction());
        mvc.perform(updateRequest()).andExpect(status().isOk());
        verify(service).update(eq(8L), any(PromptInstructionUpdateRequest.class));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder createRequest() {
        return post("/api/prompt-instructions").contentType(MediaType.APPLICATION_JSON)
                .with(csrf())
                .content("""
                        {"scope":"GLOBAL","instruction":"Guidance","priority":0,"enabled":true}
                        """);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder updateRequest() {
        return put("/api/prompt-instructions/8")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"scope":"GLOBAL","language":null,"novelId":null,
                         "instruction":"Updated guidance","priority":2,"enabled":true}
                        """);
    }
}
