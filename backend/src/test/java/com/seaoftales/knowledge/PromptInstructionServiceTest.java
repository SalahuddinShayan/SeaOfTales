package com.seaoftales.knowledge;

import com.seaoftales.content.enums.Language;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.knowledge.dto.PromptInstructionUpdateRequest;
import com.seaoftales.knowledge.entity.PromptInstruction;
import com.seaoftales.knowledge.enums.PromptInstructionScope;
import com.seaoftales.knowledge.repository.PromptInstructionRepository;
import com.seaoftales.knowledge.service.PromptInstructionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PromptInstructionServiceTest {
    private PromptInstructionRepository instructionRepository;
    private NovelRepository novelRepository;
    private PromptInstructionService service;

    @BeforeEach
    void setUp() {
        instructionRepository = mock(PromptInstructionRepository.class);
        novelRepository = mock(NovelRepository.class);
        service = new PromptInstructionService(instructionRepository, novelRepository);
    }

    @Test
    void updatesExistingInstructionAndPreservesIdentityAndCreationTime() throws Exception {
        PromptInstruction existing = existingInstruction();
        Instant createdAt = Instant.parse("2025-01-01T00:00:00Z");
        setField(existing, "createdAt", createdAt);
        when(instructionRepository.findById(12L)).thenReturn(Optional.of(existing));
        when(instructionRepository.save(existing)).thenReturn(existing);

        PromptInstruction updated = service.update(12L, new PromptInstructionUpdateRequest(
                PromptInstructionScope.GLOBAL, null, null, "  Prefer concise phrasing.  ", 3, false));

        assertSame(existing, updated);
        assertEquals(12L, updated.getId());
        assertEquals(createdAt, updated.getCreatedAt());
        assertEquals("Prefer concise phrasing.", updated.getInstruction());
        assertEquals(3, updated.getPriority());
        assertFalse(updated.isEnabled());
        assertNull(updated.getLanguage());
        assertNull(updated.getNovelId());
        verify(instructionRepository).save(existing);
    }

    @Test
    void validatesTextPriorityLanguageAndNovelDuringUpdate() {
        when(instructionRepository.findById(12L)).thenReturn(Optional.of(existingInstruction()));

        assertThrows(IllegalArgumentException.class, () -> service.update(12L, request(PromptInstructionScope.GLOBAL, null, null, "  ", 0)));
        assertThrows(IllegalArgumentException.class, () -> service.update(12L, request(PromptInstructionScope.GLOBAL, null, null, "Instruction", -1)));
        assertThrows(IllegalArgumentException.class, () -> service.update(12L, request(PromptInstructionScope.LANGUAGE, null, null, "Instruction", 0)));
        assertThrows(IllegalArgumentException.class, () -> service.update(12L, request(PromptInstructionScope.NOVEL, null, null, "Instruction", 0)));

        when(novelRepository.existsById(404L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.update(12L,
                request(PromptInstructionScope.NOVEL, null, 404L, "Instruction", 0)));
        verify(instructionRepository, never()).save(any());
    }

    @Test
    void acceptsValidLanguageAndNovelScopesAndCanReenable() {
        PromptInstruction existing = existingInstruction();
        when(instructionRepository.findById(12L)).thenReturn(Optional.of(existing));
        when(instructionRepository.save(existing)).thenReturn(existing);
        when(novelRepository.existsById(50L)).thenReturn(true);

        PromptInstruction languageInstruction = service.update(12L, new PromptInstructionUpdateRequest(
                PromptInstructionScope.LANGUAGE, Language.JAPANESE, null, "Language guidance", 1, true));
        assertEquals(Language.JAPANESE, languageInstruction.getLanguage());
        assertNull(languageInstruction.getNovelId());

        PromptInstruction novelInstruction = service.update(12L, new PromptInstructionUpdateRequest(
                PromptInstructionScope.NOVEL, null, 50L, "Novel guidance", 1, true));
        assertEquals(50L, novelInstruction.getNovelId());
        assertTrue(novelInstruction.isEnabled());
        verify(novelRepository).existsById(50L);
    }

    @Test
    void rejectsUnknownInstructionId() {
        when(instructionRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> service.update(404L,
                request(PromptInstructionScope.GLOBAL, null, null, "Instruction", 0)));
        verify(instructionRepository, never()).save(any());
    }

    private PromptInstructionUpdateRequest request(PromptInstructionScope scope, Language language,
                                                    Long novelId, String instruction, Integer priority) {
        return new PromptInstructionUpdateRequest(scope, language, novelId, instruction, priority, true);
    }

    private PromptInstruction existingInstruction() {
        PromptInstruction instruction = new PromptInstruction();
        instruction.setScope(PromptInstructionScope.GLOBAL);
        instruction.setInstruction("Existing instruction");
        instruction.setPriority(0);
        instruction.setEnabled(true);
        setField(instruction, "id", 12L);
        return instruction;
    }

    private void setField(PromptInstruction instruction, String name, Object value) {
        try {
            var field = PromptInstruction.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(instruction, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
