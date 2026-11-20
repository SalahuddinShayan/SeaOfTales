package com.seaoftales.content;

import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChapterServiceContentLimitTest {
    @Test
    void rejectsOriginalContentOverOneHundredThousandCharactersBeforePersistence() {
        NovelRepository novels = mock(NovelRepository.class);
        ChapterRepository chapters = mock(ChapterRepository.class);
        ChapterSourceRepository sources = mock(ChapterSourceRepository.class);
        when(novels.existsById(17L)).thenReturn(true);
        ChapterService service = new ChapterService(chapters, sources, novels);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                service.createChapterSource(17L, "1", "Title", "x".repeat(100_001)));

        org.junit.jupiter.api.Assertions.assertEquals(
                "Original chapter content must be 100,000 characters or fewer.", error.getMessage());
        verifyNoInteractions(chapters, sources);
    }
}
