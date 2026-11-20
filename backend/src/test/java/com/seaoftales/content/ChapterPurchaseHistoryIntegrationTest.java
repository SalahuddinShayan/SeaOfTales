package com.seaoftales.content;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.ChapterPurchaseService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:chapter_purchase_history_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional
class ChapterPurchaseHistoryIntegrationTest {
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private ChapterPurchaseService purchaseService;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private MockMvc mvc;

    @Test
    void historyIsPrivatePaginatedNewestFirstAndUsesCurrentAccessPolicy() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User reader = createUser(UserRole.READER);
        User other = createUser(UserRole.READER);
        credits.credit(reader.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                10, "history-seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, "History test funding"));

        Chapter first = createChapter("First purchased");
        Chapter second = createChapter("Second purchased");
        purchaseService.purchase(reader.getUsername(), first.getId(), "history-buy-" + UUID.randomUUID());
        purchaseService.purchase(reader.getUsername(), second.getId(), "history-buy-" + UUID.randomUUID());

        second.setTemporarilyUnavailable(true);
        chapters.saveAndFlush(second);

        mvc.perform(get("/api/chapters/purchases/me").param("page", "0").param("size", "1")
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].chapterId").value(second.getId()))
                .andExpect(jsonPath("$.content[0].chapterTitle").value("Second purchased"))
                .andExpect(jsonPath("$.content[0].readable").value(false));

        mvc.perform(get("/api/chapters/purchases/me").param("page", "1").param("size", "1")
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].chapterId").value(first.getId()))
                .andExpect(jsonPath("$.content[0].chapterTitle").value("First purchased"))
                .andExpect(jsonPath("$.content[0].readable").value(true));

        mvc.perform(get("/api/chapters/purchases/me").with(user(other.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/chapters/purchases/me"))
                .andExpect(status().isForbidden());

    }

    @Test
    void emptyHistoryReturnsAnEmptyPageForTheAuthenticatedUser() throws Exception {
        User reader = createUser(UserRole.READER);
        mvc.perform(get("/api/chapters/purchases/me").with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void walletHistoryIsOwnerScopedPaginatedNewestFirstAndIncludesAuditDetails() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User reader = createUser(UserRole.READER);
        User other = createUser(UserRole.READER);
        credits.credit(reader.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                3, "wallet-history-first-" + UUID.randomUUID(), WalletCreditReason.SUPPORT_ADJUSTMENT, "First test credit"));
        credits.credit(reader.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                7, "wallet-history-second-" + UUID.randomUUID(), WalletCreditReason.PROMOTIONAL_EVENT, "Second test credit"));

        mvc.perform(get("/api/wallet").with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(10));
        mvc.perform(get("/api/wallet/ledger").param("page", "0").param("size", "1")
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].amount").value(7))
                .andExpect(jsonPath("$.content[0].balanceAfter").value(10))
                .andExpect(jsonPath("$.content[0].creditReason").value("PROMOTIONAL_EVENT"))
                .andExpect(jsonPath("$.content[0].creditNote").value("Second test credit"));
        mvc.perform(get("/api/wallet/ledger").param("page", "1").param("size", "1")
                        .with(user(reader.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].amount").value(3))
                .andExpect(jsonPath("$.content[0].balanceAfter").value(3));
        mvc.perform(get("/api/wallet/ledger").with(user(other.getUsername()).roles("READER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/wallet/ledger"))
                .andExpect(status().isForbidden());
    }

    private User createUser(UserRole role) {
        String username = "purchase_history_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-password-hash");
        user.setRole(role);
        user.setEnabled(true);
        return users.saveAndFlush(user);
    }

    private Chapter createChapter(String content) {
        Novel novel = new Novel();
        novel.setAuthorUsername("history_author");
        novel.setTitle("Purchase history novel");
        novel.setSourceLanguage(Language.ENGLISH);
        novel.setStatus(NovelStatus.ONGOING);
        novel = novels.saveAndFlush(novel);

        Chapter chapter = new Chapter();
        chapter.setNovelId(novel.getId());
        chapter.setChapterNumber("1");
        chapter.setState(ChapterState.EDITED);
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL);
        chapter = chapters.saveAndFlush(chapter);

        ChapterEdition edition = new ChapterEdition();
        edition.setChapterId(chapter.getId());
        edition.setTitle(content);
        edition.setContent("<p>" + content + "</p>");
        editions.saveAndFlush(edition);
        return chapter;
    }
}
