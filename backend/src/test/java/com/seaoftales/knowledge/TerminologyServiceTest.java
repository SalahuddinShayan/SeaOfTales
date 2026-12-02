package com.seaoftales.knowledge;

import com.seaoftales.content.enums.Language;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.knowledge.dto.TerminologyUpdateRequest;
import com.seaoftales.knowledge.entity.Terminology;
import com.seaoftales.knowledge.enums.TerminologyScope;
import com.seaoftales.knowledge.enums.TerminologyType;
import com.seaoftales.knowledge.repository.TerminologyRepository;
import com.seaoftales.knowledge.service.TerminologyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TerminologyServiceTest {
    private TerminologyRepository terminologyRepository;
    private NovelRepository novelRepository;
    private TerminologyService service;

    @BeforeEach
    void setUp() {
        terminologyRepository = mock(TerminologyRepository.class);
        novelRepository = mock(NovelRepository.class);
        service = new TerminologyService(terminologyRepository, novelRepository);
    }

    @Test
    void updatesExistingRecordAndCanDisableItWithoutReplacingItsIdentity() {
        Terminology existing = existingEntry();
        when(terminologyRepository.findById(17L)).thenReturn(Optional.of(existing));
        when(terminologyRepository.save(existing)).thenReturn(existing);

        Terminology updated = service.update(17L, new TerminologyUpdateRequest(
                TerminologyScope.LANGUAGE, Language.JAPANESE, null, "  Source  ", "  Translation  ",
                TerminologyType.PLACE, null, null, "  note  ", false));

        assertSame(existing, updated);
        assertEquals(17L, updated.getId());
        assertEquals("Source", updated.getSourceTerm());
        assertEquals("Translation", updated.getTranslatedTerm());
        assertEquals("note", updated.getNotes());
        assertFalse(updated.isEnabled());
        verify(terminologyRepository).save(existing);
        verifyNoInteractions(novelRepository);
    }

    @Test
    void rejectsInvalidCharacterAndMissingNovelUpdates() {
        Terminology existing = existingEntry();
        when(terminologyRepository.findById(17L)).thenReturn(Optional.of(existing));
        assertThrows(IllegalArgumentException.class, () -> service.update(17L, new TerminologyUpdateRequest(
                TerminologyScope.LANGUAGE, Language.JAPANESE, null, "Name", "Name", TerminologyType.CHARACTER,
                null, null, null, true)));

        when(novelRepository.existsById(99L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.update(17L, new TerminologyUpdateRequest(
                TerminologyScope.NOVEL, null, 99L, "Place", "Place", TerminologyType.PLACE,
                null, null, null, true)));
        verify(terminologyRepository, never()).save(any());
    }

    @Test
    void updatesNovelAssociationAfterVerifyingTheNovelExists() {
        Terminology existing = existingEntry();
        when(terminologyRepository.findById(17L)).thenReturn(Optional.of(existing));
        when(novelRepository.existsById(52L)).thenReturn(true);
        when(terminologyRepository.save(existing)).thenReturn(existing);

        Terminology updated = service.update(17L, new TerminologyUpdateRequest(
                TerminologyScope.NOVEL, null, 52L, "Source", "Novel translation", TerminologyType.PLACE,
                null, null, null, true));

        assertEquals(TerminologyScope.NOVEL, updated.getScope());
        assertEquals(52L, updated.getNovelId());
        verify(novelRepository).existsById(52L);
    }

    @Test
    void rejectsUnknownTerminologyId() {
        when(terminologyRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> service.update(404L, new TerminologyUpdateRequest(
                TerminologyScope.LANGUAGE, Language.JAPANESE, null, "Term", "Term", TerminologyType.OTHER,
                null, null, null, true)));
        verify(terminologyRepository, never()).save(any());
    }

    private Terminology existingEntry() {
        Terminology entry = new Terminology();
        entry.setScope(TerminologyScope.LANGUAGE);
        entry.setLanguage(Language.JAPANESE);
        entry.setSourceTerm("Old");
        entry.setTranslatedTerm("Old translation");
        entry.setType(TerminologyType.OTHER);
        entry.setEnabled(true);
        try {
            var id = Terminology.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(entry, 17L);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
        return entry;
    }
}
