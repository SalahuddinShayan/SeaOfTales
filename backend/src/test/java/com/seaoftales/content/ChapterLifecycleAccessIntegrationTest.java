package com.seaoftales.content;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.ChapterSource;
import com.seaoftales.content.entity.ChapterTranslation;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.ChapterTranslationRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.PublicChapterReaderService;
import com.seaoftales.content.service.PublicNovelService;
import com.seaoftales.content.service.TranslationProcessingService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChapterLifecycleAccessIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private ChapterSourceRepository sources;
    @Autowired private ChapterTranslationRepository translations;
    @Autowired private TranslationProcessingService translationProcessing;
    @Autowired private EntityManager entityManager;
    @Autowired private PublicChapterReaderService publicReader;
    @Autowired private PublicNovelService publicNovels;

    private Novel novel;

    @BeforeEach
    void createNovel() {
        String suffix = UUID.randomUUID().toString();
        novel = new Novel();
        novel.setAuthorUsername("lifecycle_" + suffix.substring(0, 8));
        novel.setTitle("Lifecycle test novel");
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setStatus(NovelStatus.ONGOING);
        novel = novels.saveAndFlush(novel);
    }

    @Test
    void completingEditSetsEditorialAndPaywallStatesTogether() {
        Chapter chapter = saveChapter(ChapterState.WAITING_EDIT, null, false);

        ChapterEdition saved = translationProcessing.saveEdition(chapter.getId(), "Final title", "Final content");

        Chapter refreshed = chapters.findById(chapter.getId()).orElseThrow();
        assertEquals(chapter.getId(), saved.getChapterId());
        assertEquals(ChapterState.EDITED, refreshed.getState());
        assertEquals(ChapterAccessState.EARLY_ACCESS_PAYWALL, refreshed.getAccessState());
        assertEquals("Final content", editions.findByChapterId(chapter.getId()).orElseThrow().getContent());
    }

    @Test
    void failedEditionSaveDoesNotPartiallyChangeChapterOrCreateEdition() {
        Chapter chapter = saveChapter(ChapterState.WAITING_EDIT, null, false);

        assertThrows(RuntimeException.class,
                () -> translationProcessing.saveEdition(chapter.getId(), "x".repeat(256), "Valid content"));

        entityManager.clear();
        Chapter refreshed = chapters.findById(chapter.getId()).orElseThrow();
        assertEquals(ChapterState.WAITING_EDIT, refreshed.getState());
        assertNull(refreshed.getAccessState());
        assertNull(editions.findByChapterId(chapter.getId()).orElse(null));
    }

    @Test
    void onlyCompleteEditedAccessStateChaptersAppearInPublicNovelAndReaderResponses() throws Exception {
        Chapter legacyEdited = saveChapter(ChapterState.EDITED, null, true);
        Chapter paywall = saveChapter(ChapterState.EDITED, ChapterAccessState.EARLY_ACCESS_PAYWALL, true);
        Chapter adwall = saveChapter(ChapterState.EDITED, ChapterAccessState.EARLY_ACCESS_AD_WALL, true);
        Chapter released = saveChapter(ChapterState.EDITED, ChapterAccessState.RELEASED, true);
        Chapter paywallLifecycleState = saveChapter(ChapterState.EARLY_ACCESS_PAYWALL, null, true);
        Chapter releasedLifecycleState = saveChapter(ChapterState.RELEASED, null, true);
        Chapter incompleteReleased = saveChapter(ChapterState.EDITED, ChapterAccessState.RELEASED, false);
        Chapter markupOnlyReleased = saveChapter(ChapterState.EDITED, ChapterAccessState.RELEASED, true);
        ChapterEdition markupOnlyEdition = editions.findByChapterId(markupOnlyReleased.getId()).orElseThrow();
        markupOnlyEdition.setContent("<p><br></p><script>not visible</script>");
        editions.saveAndFlush(markupOnlyEdition);

        var publicNovel = publicNovels.getNovel(novel.getId());
        assertEquals(4, publicNovel.chapters().size());
        assertEquals(true, publicNovel.chapters().stream().anyMatch(row -> row.id().equals(released.getId())));
        assertEquals(true, publicNovel.chapters().stream().anyMatch(row -> row.id().equals(paywall.getId()) && row.price() != null));
        assertEquals(true, publicNovel.chapters().stream().anyMatch(row -> row.id().equals(paywallLifecycleState.getId())
                && row.accessState().equals(ChapterAccessState.EARLY_ACCESS_PAYWALL.name()) && row.price() != null));
        assertEquals(true, publicNovel.chapters().stream().anyMatch(row -> row.id().equals(releasedLifecycleState.getId())
                && row.accessState().equals(ChapterAccessState.RELEASED.name())));
        assertEquals(false, publicNovel.chapters().stream().anyMatch(row ->
                row.id().equals(legacyEdited.getId()) || row.id().equals(adwall.getId())
                        || row.id().equals(incompleteReleased.getId())));
        String listingJson = mvc.perform(get("/api/novels/{id}/public", novel.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(listingJson.contains("CHAPTER SECRET CONTENT"));
        assertEquals(released.getId(), publicReader.getChapter(novel.getId(), released.getId()).chapter().id());
        assertEquals(releasedLifecycleState.getId(), publicReader.getChapter(novel.getId(), releasedLifecycleState.getId()).chapter().id());
        assertThrows(IllegalArgumentException.class,
                () -> publicReader.getChapter(novel.getId(), markupOnlyReleased.getId()));

        for (Chapter locked : new Chapter[]{legacyEdited, paywall, adwall, incompleteReleased, markupOnlyReleased}) {
            mvc.perform(get("/api/novels/{novelId}/chapters/{chapterId}/public", novel.getId(), locked.getId()))
                    .andExpect(status().is(locked.equals(paywall) ? 401 : locked.equals(adwall) ? 409 : 404))
                    .andExpect(jsonPath("$.chapter.content").doesNotExist());
            mvc.perform(get("/api/comments/chapter/{chapterId}", locked.getId()))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/api/reactions/CHAPTER/{chapterId}", locked.getId()))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void accessStateChangesRequireEditorOrAdminAndRejectIncompleteOrStaleUpdates() throws Exception {
        Chapter editable = saveChapter(ChapterState.EDITED, ChapterAccessState.EARLY_ACCESS_PAYWALL, true);
        String request = accessRequest(editable, ChapterAccessState.RELEASED);

        for (String role : new String[]{"READER", "AUTHOR"}) {
            mvc.perform(patch("/api/editor/chapters/{id}/access-state", editable.getId()).with(csrf())
                            .with(user("user").roles(role)).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isForbidden());
        }

        mvc.perform(patch("/api/editor/chapters/{id}/access-state", editable.getId()).with(csrf())
                        .with(user("editor").roles("EDITOR")).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessState").value("RELEASED"))
                .andExpect(jsonPath("$.content").doesNotExist());

        mvc.perform(patch("/api/editor/chapters/{id}/access-state", editable.getId()).with(csrf())
                        .with(user("admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict());

        Chapter incomplete = saveChapter(ChapterState.EDITED, null, false);
        mvc.perform(patch("/api/editor/chapters/{id}/access-state", incomplete.getId()).with(csrf())
                        .with(user("editor").roles("EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accessRequest(incomplete, ChapterAccessState.RELEASED)))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/editor/chapters/{id}/access-state", 987654321L).with(csrf())
                        .with(user("editor").roles("EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessState\":\"RELEASED\",\"expectedAccessState\":null,\"expectedUpdatedAt\":\"2025-01-01T00:00:00Z\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(patch("/api/editor/chapters/{id}/access-state", editable.getId()).with(csrf())
                        .with(user("editor").roles("EDITOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessState\":\"PUBLIC\",\"expectedUpdatedAt\":\"2025-01-01T00:00:00Z\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectedPromptAndTranslationRoutesDoNotExposeContentToGuestsOrReaders() throws Exception {
        Chapter chapter = saveChapter(ChapterState.EDITED, ChapterAccessState.EARLY_ACCESS_PAYWALL, true);
        ChapterTranslation translation = new ChapterTranslation();
        translation.setChapterId(chapter.getId());
        translation.setTitle("Secret translation title");
        translation.setContent("SECRET TRANSLATION BODY");
        translation.setValidationStatus("VALID");
        translations.saveAndFlush(translation);

        mvc.perform(post("/api/chapters/{id}/prompt", chapter.getId()).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/chapters/{id}/translation", chapter.getId()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/chapters/{id}/translation", chapter.getId()).with(user("reader").roles("READER")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/chapters/{id}/translation", chapter.getId()).with(user("editor").roles("EDITOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.translation.content").value("SECRET TRANSLATION BODY"));
    }

    @Test
    void editorialChapterListRemainsStaffOnlyAndPublicNovelMetadataRemainsPublic() throws Exception {
        saveChapter(ChapterState.EDITED, ChapterAccessState.EARLY_ACCESS_PAYWALL, true);

        mvc.perform(get("/api/novels/{id}/public", novel.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.novel.title").value(novel.getTitle()))
                .andExpect(jsonPath("$.chapters.length()").value(1));
        mvc.perform(get("/api/novels/{id}/chapters", novel.getId()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/novels/{id}/chapters", novel.getId()).with(user("editor").roles("EDITOR")))
                .andExpect(status().isOk());
    }

    @Test
    void latestNovelUpdateCountExcludesNovelWhoseOnlyChapterIsTemporarilyUnavailable() {
        Chapter released = saveChapter(ChapterState.EDITED, ChapterAccessState.RELEASED, true);
        Novel hiddenNovel = new Novel();
        hiddenNovel.setAuthorUsername("hidden_" + UUID.randomUUID().toString().substring(0, 8));
        hiddenNovel.setTitle("Unavailable-only novel");
        hiddenNovel.setSourceLanguage(Language.JAPANESE);
        hiddenNovel.setStatus(NovelStatus.ONGOING);
        hiddenNovel = novels.saveAndFlush(hiddenNovel);
        Chapter hidden = new Chapter();
        hidden.setNovelId(hiddenNovel.getId());
        hidden.setChapterNumber("1");
        hidden.setState(ChapterState.EDITED);
        hidden.setAccessState(ChapterAccessState.RELEASED);
        hidden = chapters.saveAndFlush(hidden);
        ChapterSource hiddenSource = new ChapterSource();
        hiddenSource.setChapterId(hidden.getId()); hiddenSource.setTitle("Hidden source"); hiddenSource.setContent("Hidden source body");
        sources.saveAndFlush(hiddenSource);
        ChapterEdition hiddenEdition = new ChapterEdition();
        hiddenEdition.setChapterId(hidden.getId()); hiddenEdition.setTitle("Hidden chapter"); hiddenEdition.setContent("Hidden body");
        editions.saveAndFlush(hiddenEdition);
        hidden.setTemporarilyUnavailable(true);
        chapters.saveAndFlush(hidden);

        var page = chapters.findLatestNovelUpdateIds(PageRequest.of(0, 10));

        assertEquals(1, page.getTotalElements());
        assertEquals(java.util.List.of(novel.getId()), page.getContent());
        assertEquals(novel.getId(), released.getNovelId());
    }

    @Test
    void finalizationRejectsTitlesAndContentWithoutVisibleTextBeforeChangingState() {
        Chapter chapter = saveChapter(ChapterState.WAITING_EDIT, null, false);

        assertThrows(IllegalArgumentException.class,
                () -> translationProcessing.saveEdition(chapter.getId(), "   ", "Visible text"));
        assertThrows(IllegalArgumentException.class,
                () -> translationProcessing.saveEdition(chapter.getId(), "Title", "<p><br></p><script>hidden()</script><style>.x{}</style>"));

        entityManager.clear();
        Chapter unchanged = chapters.findById(chapter.getId()).orElseThrow();
        assertEquals(ChapterState.WAITING_EDIT, unchanged.getState());
        assertNull(unchanged.getAccessState());
        assertNull(editions.findByChapterId(chapter.getId()).orElse(null));
    }

    private Chapter saveChapter(ChapterState state, ChapterAccessState accessState, boolean withEdition) {
        Chapter chapter = new Chapter();
        chapter.setNovelId(novel.getId());
        chapter.setChapterNumber(UUID.randomUUID().toString());
        chapter.setState(state);
        chapter.setAccessState(accessState);
        chapter = chapters.saveAndFlush(chapter);
        ChapterSource source = new ChapterSource();
        source.setChapterId(chapter.getId());
        source.setTitle("Source title");
        source.setContent("SECRET SOURCE BODY");
        sources.saveAndFlush(source);
        if (withEdition) {
            ChapterEdition edition = new ChapterEdition();
            edition.setChapterId(chapter.getId());
            edition.setTitle("Chapter title");
            edition.setContent("CHAPTER SECRET CONTENT");
            editions.saveAndFlush(edition);
        }
        return chapter;
    }

    private String accessRequest(Chapter chapter, ChapterAccessState newState) {
        String expectedState = chapter.getAccessState() == null ? "null"
                : "\"" + chapter.getAccessState().name() + "\"";
        return "{\"accessState\":\"" + newState.name() + "\",\"expectedAccessState\":"
                + expectedState + ",\"expectedUpdatedAt\":\"" + chapter.getUpdatedAt() + "\"}";
    }
}
