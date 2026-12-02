package com.seaoftales.content;

import com.seaoftales.content.entity.ChapterSource;
import com.seaoftales.content.enums.ChapterOrigin;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChapterOriginMigrationTest {
    @Test
    void sourceDefaultsToLegacyUnknownAndMigrationBackfillsExistingRows() throws IOException {
        assertEquals(ChapterOrigin.LEGACY_UNKNOWN, new ChapterSource().getOrigin());

        try (InputStream migration = getClass().getResourceAsStream(
                "/db/migration/V6__Add_chapter_source_origin.sql")) {
            assertTrue(migration != null, "V6 migration must be packaged");
            String sql = new String(migration.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(sql.contains("ADD COLUMN origin VARCHAR(30) NOT NULL DEFAULT 'LEGACY_UNKNOWN'"),
                    "Adding the non-null default must classify all pre-existing rows as unknown");
        }
    }
}
