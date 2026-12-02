package com.seaoftales.content;

import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterOrigin;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminNovelManagementIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterService chapters;
    @Autowired private ChapterRepository chapterRepository;
    @Autowired private ChapterSourceRepository chapterSources;

    @Test
    void adminCanUpdateMetadataStatusAndReassignWithoutChangingChapterHistory() throws Exception {
        String suffix = suffix();
        User previousAuthor = saveUser("old_" + suffix, UserRole.AUTHOR, true);
        User nextAuthor = saveUser("new_" + suffix, UserRole.AUTHOR, true);
        Novel novel = saveNovel(previousAuthor.getUsername());
        var source = chapters.createChapterSource(novel.getId(), "7", "Prior submission", "source text",
                null, ChapterOrigin.AUTHOR_SUBMISSION);

        mvc.perform(updateRequest(novel.getId(), nextAuthor.getUsername(), "Updated title", "Updated description",
                        "KOREAN", "COMPLETED")
                        .with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.authorUsername").value(nextAuthor.getUsername()))
                .andExpect(jsonPath("$.sourceLanguage").value("KOREAN"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.coverImage").doesNotExist())
                .andExpect(jsonPath("$.coverUrl").doesNotExist());

        mvc.perform(get("/api/author/novels").with(user(previousAuthor.getUsername()).roles("AUTHOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + novel.getId() + ")]").isEmpty());
        mvc.perform(get("/api/author/novels").with(user(nextAuthor.getUsername()).roles("AUTHOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + novel.getId() + ")].title").value("Updated title"));

        var persistedSource = chapterSources.findByChapterId(source.getChapterId()).orElseThrow();
        assertEquals(ChapterOrigin.AUTHOR_SUBMISSION, persistedSource.getOrigin());
        assertEquals("Prior submission", persistedSource.getTitle());
        assertEquals(novel.getId(), chapterRepository.findById(source.getChapterId()).orElseThrow().getNovelId());
    }

    @Test
    void adminCanLoadNovelAndEligibleAuthorsWithoutSensitiveUserFields() throws Exception {
        String suffix = suffix();
        User author = saveUser("eligible_" + suffix, UserRole.AUTHOR, true);
        User disabledAuthor = saveUser("disabled_" + suffix, UserRole.AUTHOR, false);
        User reader = saveUser("reader_" + suffix, UserRole.READER, true);
        Novel novel = saveNovel(author.getUsername());

        mvc.perform(get("/api/admin/novels/{id}", novel.getId()).with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorUsername").value(author.getUsername()))
                .andExpect(jsonPath("$.sourceLanguage").value("JAPANESE"))
                .andExpect(jsonPath("$.status").value("ONGOING"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.coverImage").doesNotExist());
        mvc.perform(get("/api/admin/novels/authors").with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username == '" + author.getUsername() + "')].enabled").value(true))
                .andExpect(jsonPath("$[?(@.username == '" + disabledAuthor.getUsername() + "')].enabled").value(false))
                .andExpect(jsonPath("$[?(@.username == '" + reader.getUsername() + "')]").isEmpty())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void missingNovelInvalidAuthorAndInvalidMetadataAreRejected() throws Exception {
        String suffix = suffix();
        User author = saveUser("valid_" + suffix, UserRole.AUTHOR, true);
        User reader = saveUser("reader_" + suffix, UserRole.READER, true);
        User disabledAuthor = saveUser("disabled_" + suffix, UserRole.AUTHOR, false);
        Novel novel = saveNovel(author.getUsername());

        mvc.perform(updateRequest(999999L, author.getUsername(), "Title", "", "JAPANESE", "ONGOING")
                        .with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mvc.perform(updateRequest(novel.getId(), reader.getUsername(), "Title", "", "JAPANESE", "ONGOING")
                        .with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(updateRequest(novel.getId(), disabledAuthor.getUsername(), "Title", "", "JAPANESE", "ONGOING")
                        .with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(updateRequest(novel.getId(), author.getUsername(), "   ", "", "JAPANESE", "ONGOING")
                        .with(user("novel_admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonAdminCannotReadOrUpdateAdminNovelEndpoints() throws Exception {
        String suffix = suffix();
        User author = saveUser("author_" + suffix, UserRole.AUTHOR, true);
        Novel novel = saveNovel(author.getUsername());
        mvc.perform(get("/api/admin/novels/{id}", novel.getId()).with(user("reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(updateRequest(novel.getId(), author.getUsername(), "Title", "", "JAPANESE", "ONGOING")
                        .with(user("reader").roles("READER")))
                .andExpect(status().isForbidden());
    }

    private MockMultipartHttpServletRequestBuilder updateRequest(Long novelId, String author,
                                                                  String title, String description,
                                                                  String language, String status) {
        return multipart("/api/admin/novels/{id}", novelId)
                .with(csrf())
                .param("title", title)
                .param("authorUsername", author)
                .param("sourceLanguage", language)
                .param("description", description)
                .param("status", status)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .with(request -> { request.setMethod("PUT"); return request; });
    }

    private User saveUser(String username, UserRole role, boolean enabled) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPasswordHash("test-only-password-hash");
        user.setRole(role);
        user.setPreferredLanguage(Language.ENGLISH);
        user.setEnabled(enabled);
        return users.saveAndFlush(user);
    }

    private Novel saveNovel(String authorUsername) {
        Novel novel = new Novel();
        novel.setTitle("Existing " + suffix());
        novel.setAuthorUsername(authorUsername);
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setDescription("Existing description");
        novel.setStatus(NovelStatus.ONGOING);
        return novels.saveAndFlush(novel);
    }

    private String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }
}
