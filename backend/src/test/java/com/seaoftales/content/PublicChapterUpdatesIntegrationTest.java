package com.seaoftales.content;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.ChapterSource;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.PublicHomeService;
import com.seaoftales.content.service.PublicNovelService;
import com.seaoftales.content.service.PublicUpdatesService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:public_chapter_updates_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional
class PublicChapterUpdatesIntegrationTest {
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterSourceRepository sources;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private PublicHomeService home;
    @Autowired private PublicUpdatesService updates;
    @Autowired private PublicNovelService publicNovels;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;

    @Test
    void updatesIncludePaywallAndReleasedWithSafeMetadataAndExcludeUnavailableOrUnpublished() throws Exception {
        Novel novel = createNovel();
        Chapter paywall = createChapter(novel, "12", ChapterState.EDITED,
                ChapterAccessState.EARLY_ACCESS_PAYWALL, "Paywall title", "PAYWALL PRIVATE BODY");
        Chapter released = createChapter(novel, "11", ChapterState.EDITED,
                ChapterAccessState.RELEASED, "Released title", "RELEASED BODY");
        Chapter unpublished = createChapter(novel, "13", ChapterState.EDITED,
                null, "Draft title", "DRAFT BODY");
        Chapter unavailable = createChapter(novel, "10", ChapterState.EDITED,
                ChapterAccessState.EARLY_ACCESS_PAYWALL, "Unavailable title", "UNAVAILABLE BODY");
        unavailable.setTemporarilyUnavailable(true);
        chapters.saveAndFlush(unavailable);

        var updatesForNovel = updates.getUpdates(0, 20).content().stream()
                .filter(row -> row.novel().id().equals(novel.getId()))
                .findFirst().orElseThrow();
        assertEquals(2, updatesForNovel.recentChapters().size());
        assertTrue(updatesForNovel.recentChapters().stream().anyMatch(row ->
                row.id().equals(paywall.getId())
                        && row.accessState().equals(ChapterAccessState.EARLY_ACCESS_PAYWALL.name())
                        && row.price() != null));
        assertTrue(updatesForNovel.recentChapters().stream().anyMatch(row ->
                row.id().equals(released.getId())
                        && row.accessState().equals(ChapterAccessState.RELEASED.name())));
        assertFalse(updatesForNovel.recentChapters().stream().anyMatch(row ->
                row.id().equals(unpublished.getId()) || row.id().equals(unavailable.getId())));

        var response = publicNovels.getNovel(novel.getId());
        assertEquals(2, response.chapters().size());
        String listingJson = mvc.perform(get("/api/novels/{id}/public", novel.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapters[0].accessState").exists())
                .andReturn().getResponse().getContentAsString();
        assertFalse(listingJson.contains("PAYWALL PRIVATE BODY"));
        assertFalse(listingJson.contains("RELEASED BODY"));
    }

    @Test
    void homePrefersNewestPaywallOverLaterReleasedAndFallsBackToReleased() {
        Novel preferredNovel = createNovel();
        Chapter paywall = createChapter(preferredNovel, "2", ChapterState.EDITED,
                ChapterAccessState.EARLY_ACCESS_PAYWALL, "Early title", "EARLY BODY");
        Chapter releasedLater = createChapter(preferredNovel, "3", ChapterState.EDITED,
                ChapterAccessState.RELEASED, "Later released title", "RELEASED BODY");
        setUpdatedAt(paywall, "2026-10-01T10:00:00Z");
        setUpdatedAt(releasedLater, "2026-10-30T10:00:00Z");

        Novel fallbackNovel = createNovel();
        Chapter released = createChapter(fallbackNovel, "1", ChapterState.EDITED,
                ChapterAccessState.RELEASED, "Fallback title", "FALLBACK BODY");
        setUpdatedAt(released, "2026-10-29T10:00:00Z");

        var rows = home.getHome().latestUpdates();
        var preferred = rows.stream().filter(row -> row.novel().id().equals(preferredNovel.getId()))
                .findFirst().orElseThrow();
        assertEquals(1, preferred.recentChapters().size());
        assertEquals(paywall.getId(), preferred.recentChapters().getFirst().id());
        assertEquals(ChapterAccessState.EARLY_ACCESS_PAYWALL.name(),
                preferred.recentChapters().getFirst().accessState());
        assertEquals(Instant.parse("2026-10-01T10:00:00Z"), preferred.latestUpdatedAt());

        var fallback = rows.stream().filter(row -> row.novel().id().equals(fallbackNovel.getId()))
                .findFirst().orElseThrow();
        assertEquals(released.getId(), fallback.recentChapters().getFirst().id());
        assertEquals(ChapterAccessState.RELEASED.name(), fallback.recentChapters().getFirst().accessState());
    }

    @Test
    void novelChapterListUsesNumericNewestFirstOrdering() {
        Novel novel = createNovel();
        createChapter(novel, "1", ChapterState.EDITED, ChapterAccessState.RELEASED, "One", "BODY ONE");
        createChapter(novel, "10", ChapterState.EDITED, ChapterAccessState.RELEASED, "Ten", "BODY TEN");
        createChapter(novel, "2", ChapterState.EDITED, ChapterAccessState.EARLY_ACCESS_PAYWALL, "Two", "BODY TWO");

        var response = publicNovels.getNovel(novel.getId());
        assertEquals(java.util.List.of("10", "2", "1"),
                response.chapters().stream().map(row -> row.chapterNumber()).toList());
        for (var chapter : response.chapters()) assertNotNull(chapter.accessState());
    }

    private Novel createNovel() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Novel novel = new Novel();
        novel.setTitle("Public update " + suffix);
        novel.setAuthorUsername("public_update_" + suffix);
        novel.setSourceLanguage(Language.ENGLISH);
        novel.setStatus(NovelStatus.ONGOING);
        return novels.saveAndFlush(novel);
    }

    private Chapter createChapter(Novel novel, String number, ChapterState state, ChapterAccessState accessState,
                                  String title, String content) {
        Chapter chapter = new Chapter();
        chapter.setNovelId(novel.getId());
        chapter.setChapterNumber(number);
        chapter.setState(state);
        chapter.setAccessState(accessState);
        chapter = chapters.saveAndFlush(chapter);

        ChapterSource source = new ChapterSource();
        source.setChapterId(chapter.getId());
        source.setTitle("Source " + title);
        source.setContent("Source body");
        sources.saveAndFlush(source);

        ChapterEdition edition = new ChapterEdition();
        edition.setChapterId(chapter.getId());
        edition.setTitle(title);
        edition.setContent("<p>" + content + "</p>");
        editions.saveAndFlush(edition);
        return chapter;
    }

    private void setUpdatedAt(Chapter chapter, String value) {
        jdbc.update("UPDATE chapters SET updated_at = ? WHERE id = ?",
                Timestamp.from(Instant.parse(value)), chapter.getId());
    }
}
