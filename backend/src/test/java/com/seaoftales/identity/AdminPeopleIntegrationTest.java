package com.seaoftales.identity;

import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterOrigin;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminPeopleIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterService chapters;

    @Test
    void adminCanRetrievePaginatedDirectoryAndSearchUsernameOrEmail() throws Exception {
        String suffix = suffix();
        saveUser("people_a_" + suffix, "first_" + suffix + "@example.com", UserRole.READER);
        saveUser("people_b_" + suffix, "second_" + suffix + "@example.com", UserRole.AUTHOR);
        saveUser("people_c_" + suffix, "third_" + suffix + "@example.com", UserRole.READER);

        mvc.perform(get("/api/admin/people").with(user("people_admin").roles("ADMIN"))
                        .param("search", suffix).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(get("/api/admin/people").with(user("people_admin").roles("ADMIN"))
                        .param("search", "PEOPLE_A_" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].username").value("people_a_" + suffix));

        mvc.perform(get("/api/admin/people").with(user("people_admin").roles("ADMIN"))
                        .param("search", "SECOND_" + suffix + "@EXAMPLE.COM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("second_" + suffix + "@example.com"));
    }

    @Test
    void detailsExposeSafeFieldsAndNoAuthorSectionForNonAuthor() throws Exception {
        User reader = saveUser("reader_" + suffix(), "reader@example.com", UserRole.READER);
        reader.setPasswordHash("sensitive_password_hash_value");
        reader.setProfilePicture("internal-storage-reference");
        users.saveAndFlush(reader);

        mvc.perform(get("/api/admin/people/{userId}", reader.getId()).with(user("people_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reader.getId()))
                .andExpect(jsonPath("$.username").value(reader.getUsername()))
                .andExpect(jsonPath("$.role").value("READER"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.authorDetails").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.profilePicture").doesNotExist());
    }

    @Test
    void authorDetailsIncludeCurrentAssignmentsAndOnlyAuthorOriginContributions() throws Exception {
        String authorName = "author_" + suffix();
        User author = saveUser(authorName, authorName + "@example.com", UserRole.AUTHOR);
        Novel novel = saveNovel("Assigned " + suffix(), authorName);
        chapters.createChapterSource(novel.getId(), "1", "Author source", "source", null, ChapterOrigin.AUTHOR_SUBMISSION);
        chapters.createChapterSource(novel.getId(), "2", "Admin source", "source", null, ChapterOrigin.ADMIN_CREATED);
        chapters.createChapterSource(novel.getId(), "3", "Legacy source", "source", null, ChapterOrigin.LEGACY_UNKNOWN);

        mvc.perform(get("/api/admin/people/{userId}", author.getId()).with(user("people_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorDetails.assignedNovels.length()").value(1))
                .andExpect(jsonPath("$.authorDetails.assignedNovels[0].title").value(novel.getTitle()))
                .andExpect(jsonPath("$.authorDetails.assignedNovels[0].chapterCount").value(3))
                .andExpect(jsonPath("$.authorDetails.contributions.totalElements").value(1))
                .andExpect(jsonPath("$.authorDetails.contributions.content[0].originalTitle").value("Author source"))
                .andExpect(jsonPath("$.authorDetails.contributions.content[0].novelTitle").value(novel.getTitle()));
    }

    @Test
    void unknownUserReturnsNotFoundAndNonAdminIsRejected() throws Exception {
        mvc.perform(get("/api/admin/people/999999999").with(user("people_admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/people").with(user("people_reader").roles("READER")))
                .andExpect(status().isForbidden());
    }

    private User saveUser(String username, String email, UserRole role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash("test-only-password-hash");
        user.setRole(role);
        user.setPreferredLanguage(Language.ENGLISH);
        user.setEnabled(true);
        return users.saveAndFlush(user);
    }

    private Novel saveNovel(String title, String authorUsername) {
        Novel novel = new Novel();
        novel.setTitle(title);
        novel.setAuthorUsername(authorUsername);
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setStatus(NovelStatus.ONGOING);
        return novels.saveAndFlush(novel);
    }

    private String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }
}
