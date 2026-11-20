package com.seaoftales.content;

import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChapterServiceChapterNumberValidationTest {
    @Test
    void rejectsNonPositiveAndNonIntegerNumbersBeforePersistence() {
        NovelRepository novels = mock(NovelRepository.class);
        ChapterRepository chapters = mock(ChapterRepository.class);
        ChapterSourceRepository sources = mock(ChapterSourceRepository.class);
        when(novels.existsById(17L)).thenReturn(true);
        ChapterService service = new ChapterService(chapters, sources, novels);

        for (String invalid : new String[] { "-1", "0", "1.5", "chapter one" }) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
                    service.createChapterSource(17L, invalid, "Title", "Source"));
            assertEquals("챕터 번호는 1 이상의 정수여야 합니다.", error.getMessage());
        }

        verifyNoInteractions(chapters, sources);
    }
}
