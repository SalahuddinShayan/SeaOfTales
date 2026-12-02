package com.seaoftales.content;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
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
        "spring.datasource.url=jdbc:h2:mem:admin_gift_history_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional
class AdminGiftHistoryIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private PearlGiftRepository gifts;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;

    @Test
    void adminCanPageNewestFirstWithPeopleAmountsContextAndVerifiedLedgerReference() throws Exception {
        User firstSender = createUser(UserRole.READER);
        User secondSender = createUser(UserRole.READER);
        User author = createUser(UserRole.AUTHOR);
        Novel novel = createNovel(author.getUsername());
        Chapter chapter = createChapter(novel.getId());
        createEdition(chapter.getId());
        PearlGift first = createGift(firstSender, author, PearlGiftSourceType.AUTHOR_PROFILE,
                null, null, 1, 100);
        PearlGift second = createGift(secondSender, author, PearlGiftSourceType.CHAPTER,
                novel.getId(), chapter.getId(), 3, 300);

        mvc.perform(get("/api/admin/gifts").with(user("gift_admin").roles("ADMIN"))
                        .param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].id").value(second.getId()))
                .andExpect(jsonPath("$.content[0].sender.id").value(secondSender.getId()))
                .andExpect(jsonPath("$.content[0].sender.username").value(secondSender.getUsername()))
                .andExpect(jsonPath("$.content[0].recipientAuthor.id").value(author.getId()))
                .andExpect(jsonPath("$.content[0].recipientAuthor.username").value(author.getUsername()))
                .andExpect(jsonPath("$.content[0].pearlQuantity").value(3))
                .andExpect(jsonPath("$.content[0].seashellsSpent").value(300))
                .andExpect(jsonPath("$.content[0].sourceType").value("CHAPTER"))
                .andExpect(jsonPath("$.content[0].source.novelId").value(novel.getId()))
                .andExpect(jsonPath("$.content[0].source.novelTitle").value(novel.getTitle()))
                .andExpect(jsonPath("$.content[0].source.chapterId").value(chapter.getId()))
                .andExpect(jsonPath("$.content[0].source.chapterNumber").value("7"))
                .andExpect(jsonPath("$.content[0].source.chapterTitle").value("Current chapter edition"))
                .andExpect(jsonPath("$.content[0].walletLedgerEntryId").value(second.getWalletLedgerEntryId()))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.id").value(second.getWalletLedgerEntryId()))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.transactionType").value("PEARL_GIFT_DEBIT"))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.amount").value(-300))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].idempotencyKey").doesNotExist())
                .andExpect(jsonPath("$.content[0].sender.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.idempotencyKey").doesNotExist())
                .andExpect(jsonPath("$.content[0].walletLedgerEntry.balanceAfter").doesNotExist());

        mvc.perform(get("/api/admin/gifts").with(user("gift_admin").roles("ADMIN"))
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(first.getId()))
                .andExpect(jsonPath("$.content[0].sourceType").value("AUTHOR_PROFILE"))
                .andExpect(jsonPath("$.content[0].source.novelId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].source.chapterId").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void emptyResultsArePagedAndNonAdminAccessIsRejected() throws Exception {
        mvc.perform(get("/api/admin/gifts").with(user("gift_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));

        mvc.perform(get("/api/admin/gifts").with(user("gift_reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/gifts").with(user("gift_admin").roles("ADMIN"))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingOrMismatchedLedgerRecordIsReportedWithoutInferringIt() throws Exception {
        User sender = createUser(UserRole.READER);
        User author = createUser(UserRole.AUTHOR);
        long missingLedgerId = Long.MAX_VALUE;
        gifts.saveAndFlush(new PearlGift(sender.getId(), author.getId(), 1, 100,
                PearlGiftSourceType.AUTHOR_PROFILE, null, null, missingLedgerId,
                "gift-" + UUID.randomUUID()));

        mvc.perform(get("/api/admin/gifts").with(user("gift_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].walletLedgerEntryId").value(missingLedgerId))
                .andExpect(jsonPath("$.content[0].walletLedgerEntry").value(org.hamcrest.Matchers.nullValue()));
    }

    private User createUser(UserRole role) {
        String username = "gift_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-only-sensitive-hash");
        user.setRole(role);
        return users.saveAndFlush(user);
    }

    private Novel createNovel(String authorUsername) {
        Novel novel = new Novel();
        novel.setAuthorUsername(authorUsername);
        novel.setTitle("Gift history novel " + UUID.randomUUID());
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setStatus(NovelStatus.ONGOING);
        return novels.saveAndFlush(novel);
    }

    private Chapter createChapter(Long novelId) {
        Chapter chapter = new Chapter();
        chapter.setNovelId(novelId);
        chapter.setChapterNumber("7");
        chapter.setState(ChapterState.EDITED);
        return chapters.saveAndFlush(chapter);
    }

    private void createEdition(Long chapterId) {
        ChapterEdition edition = new ChapterEdition();
        edition.setChapterId(chapterId);
        edition.setTitle("Current chapter edition");
        edition.setContent("<p>test only</p>");
        editions.saveAndFlush(edition);
    }

    private PearlGift createGift(User sender, User author, PearlGiftSourceType sourceType,
                                 Long novelId, Long chapterId, long pearls, long seashells) {
        WalletAccount wallet = wallets.saveAndFlush(new WalletAccount(sender.getId(), CurrencyId.PLATFORM_CREDIT));
        String key = "gift-" + UUID.randomUUID();
        WalletLedgerEntry entry = ledger.saveAndFlush(new WalletLedgerEntry(wallet.getId(), sender.getId(),
                CurrencyId.PLATFORM_CREDIT, -seashells, 900, WalletTransactionType.PEARL_GIFT_DEBIT,
                "gift-ledger-" + key, sender.getId()));
        return gifts.saveAndFlush(new PearlGift(sender.getId(), author.getId(), pearls, seashells,
                sourceType, novelId, chapterId, entry.getId(), key));
    }
}
