package com.seaoftales.content;

import com.seaoftales.content.dto.PearlGiftDtos;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.content.service.PearlGiftException;
import com.seaoftales.content.service.PearlGiftService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pearl_gift_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class PearlGiftIntegrationTest {
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private PearlGiftRepository gifts;
    @Autowired private WalletAccountRepository wallets;
    @Autowired private WalletLedgerRepository ledger;
    @Autowired private AdminWalletCreditService credits;
    @Autowired private PearlGiftService giftService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;

    @Test
    void oneAndMultiplePearlsDebitReaderAndRecordGiftWithoutCreditingAuthor() throws Exception {
        User sender = createUser(UserRole.READER);
        User admin = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        Novel novel = createNovel(author.getUsername(), NovelStatus.UPCOMING);
        fund(sender, admin, 1_000);

        mvc.perform(post("/api/author-gifts").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .header("Idempotency-Key", "one-" + UUID.randomUUID())
                        .contentType("application/json")
                        .content(novelRequest(novel.getId(), 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorUsername").value(author.getUsername()))
                .andExpect(jsonPath("$.source.sourceType").value("NOVEL"))
                .andExpect(jsonPath("$.pearlQuantity").value(1))
                .andExpect(jsonPath("$.totalSeashellsSpent").value(100))
                .andExpect(jsonPath("$.walletBalance").value(900));

        String multipleKey = "many-" + UUID.randomUUID();
        mvc.perform(post("/api/author-gifts").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .header("Idempotency-Key", multipleKey)
                        .contentType("application/json")
                        .content(novelRequest(novel.getId(), 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pearlQuantity").value(3))
                .andExpect(jsonPath("$.totalSeashellsSpent").value(300))
                .andExpect(jsonPath("$.walletBalance").value(600));

        var senderWallet = wallets.findByUserIdAndCurrencyId(sender.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow();
        assertEquals(600, senderWallet.getBalance());
        assertTrue(wallets.findByUserIdAndCurrencyId(author.getId(), CurrencyId.PLATFORM_CREDIT).isEmpty());

        PearlGift saved = gifts.findBySenderUserIdAndIdempotencyKey(sender.getId(), multipleKey).orElseThrow();
        assertEquals(author.getId(), saved.getRecipientAuthorUserId());
        assertEquals(novel.getId(), saved.getNovelId());
        assertEquals(3, saved.getPearlQuantity());
        assertEquals(300, saved.getSeashellsSpent());
        assertEquals(PearlGiftSourceType.NOVEL, saved.getSourceType());

        var debit = ledger.findByIdempotencyKey("pearl-gift:" + sender.getId() + ":" + multipleKey).orElseThrow();
        assertEquals(saved.getWalletLedgerEntryId(), debit.getId());
        assertEquals(sender.getId(), debit.getUserId());
        assertEquals(-300, debit.getAmount());
        assertEquals(WalletTransactionType.PEARL_GIFT_DEBIT, debit.getTransactionType());
        assertEquals(600, debit.getBalanceAfter());
    }

    @Test
    void previewResolvesAuthorAndSourceAndRejectsSelfGiftAndInvalidAuthor() throws Exception {
        User sender = createUser(UserRole.READER);
        User author = createUser(UserRole.AUTHOR);
        User reader = createUser(UserRole.READER);
        Novel novelWithInvalidAuthor = createNovel(reader.getUsername(), NovelStatus.UPCOMING);

        mvc.perform(post("/api/author-gifts/preview").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .contentType("application/json")
                        .content(profileRequest(author.getUsername(), 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorUsername").value(author.getUsername()))
                .andExpect(jsonPath("$.pearlPrice").value(100))
                .andExpect(jsonPath("$.totalSeashellCost").value(200))
                .andExpect(jsonPath("$.walletBalance").value(0));

        mvc.perform(post("/api/author-gifts/preview").with(csrf())
                        .with(user(author.getUsername()).roles("AUTHOR"))
                        .contentType("application/json")
                        .content(profileRequest(author.getUsername(), 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("self_gifting_not_allowed"));

        mvc.perform(post("/api/author-gifts/preview").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .contentType("application/json")
                        .content(profileRequest(reader.getUsername(), 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("author_not_found"));

        mvc.perform(post("/api/author-gifts/preview").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .contentType("application/json")
                        .content(novelRequest(novelWithInvalidAuthor.getId(), 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("invalid_author_relationship"));
    }

    @Test
    void unpublishedNovelIsEligibleButUnpublishedChapterAndMismatchedChapterNovelAreRejected() throws Exception {
        User sender = createUser(UserRole.READER);
        User admin = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        Novel unpublishedNovel = createNovel(author.getUsername(), NovelStatus.UPCOMING);
        Novel otherNovel = createNovel(author.getUsername(), NovelStatus.ONGOING);
        Chapter unreleased = createChapter(unpublishedNovel.getId(), ChapterState.EDITED,
                ChapterAccessState.EARLY_ACCESS_PAYWALL);
        Chapter released = createChapter(otherNovel.getId(), ChapterState.EDITED, ChapterAccessState.RELEASED);
        fund(sender, admin, 500);

        PearlGiftDtos.GiftReceipt novelGift = giftService.gift(sender.getUsername(),
                novelGiftRequest(unpublishedNovel.getId(), 1), "unpublished-novel-" + UUID.randomUUID());
        assertEquals(unpublishedNovel.getId(), novelGift.source().novelId());

        assertThrows(PearlGiftException.class, () -> giftService.gift(sender.getUsername(),
                chapterGiftRequest(unpublishedNovel.getId(), unreleased.getId(), 1),
                "unreleased-" + UUID.randomUUID()));
        assertThrows(PearlGiftException.class, () -> giftService.gift(sender.getUsername(),
                chapterGiftRequest(unpublishedNovel.getId(), released.getId(), 1),
                "mismatch-" + UUID.randomUUID()));

        PearlGiftDtos.GiftReceipt chapterGift = giftService.gift(sender.getUsername(),
                chapterGiftRequest(null, released.getId(), 2), "released-" + UUID.randomUUID());
        assertEquals(otherNovel.getId(), chapterGift.source().novelId());
        assertEquals(released.getId(), chapterGift.source().chapterId());
        assertEquals("Chapter " + released.getChapterNumber(), chapterGift.source().chapterTitle());
    }

    @Test
    void insufficientFundsAndSelfGiftingDoNotCreateGiftOrDebit() throws Exception {
        User sender = createUser(UserRole.READER);
        User admin = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        fund(sender, admin, 99);

        mvc.perform(post("/api/author-gifts").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .header("Idempotency-Key", "poor-" + UUID.randomUUID())
                        .contentType("application/json")
                        .content(profileRequest(author.getUsername(), 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("insufficient_balance"));

        assertEquals(99, wallets.findByUserIdAndCurrencyId(sender.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(0, gifts.countBySenderUserId(sender.getId()));
        assertEquals(1, ledger.countByWalletId(wallets.findByUserIdAndCurrencyId(
                sender.getId(), CurrencyId.PLATFORM_CREDIT).orElseThrow().getId()));

        assertThrows(PearlGiftException.class, () -> giftService.gift(author.getUsername(),
                profileGiftRequest(author.getUsername(), 1), "self-" + UUID.randomUUID()));
        assertTrue(wallets.findByUserIdAndCurrencyId(author.getId(), CurrencyId.PLATFORM_CREDIT).isEmpty());
    }

    @Test
    void sameKeyRetryReturnsExistingGiftAndDifferentPayloadIsRejected() {
        User sender = createUser(UserRole.READER);
        User admin = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        Novel firstNovel = createNovel(author.getUsername(), NovelStatus.UPCOMING);
        Novel secondNovel = createNovel(author.getUsername(), NovelStatus.COMPLETED);
        fund(sender, admin, 1_000);
        String key = "retry-" + UUID.randomUUID();
        PearlGiftDtos.GiftRequest request = novelGiftRequest(firstNovel.getId(), 2);

        PearlGiftDtos.GiftReceipt first = giftService.gift(sender.getUsername(), request, key);
        PearlGiftDtos.GiftReceipt retry = giftService.gift(sender.getUsername(), request, key);
        assertEquals(first.giftId(), retry.giftId());
        assertEquals(first.totalSeashellsSpent(), retry.totalSeashellsSpent());
        assertThrows(PearlGiftException.class,
                () -> giftService.gift(sender.getUsername(), novelGiftRequest(firstNovel.getId(), 3), key));
        assertThrows(PearlGiftException.class,
                () -> giftService.gift(sender.getUsername(), novelGiftRequest(secondNovel.getId(), 2), key));

        assertEquals(800, wallets.findByUserIdAndCurrencyId(sender.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(1, gifts.countBySenderUserId(sender.getId()));
        assertTrue(ledger.findByIdempotencyKey("pearl-gift:" + sender.getId() + ":" + key).isPresent());
    }

    @Test
    void concurrentSameKeyRequestsCreateOneGiftAndOneDebit() throws Exception {
        User sender = createUser(UserRole.READER);
        User admin = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        fund(sender, admin, 500);
        PearlGiftDtos.GiftRequest request = profileGiftRequest(author.getUsername(), 2);
        String key = "concurrent-" + UUID.randomUUID();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<PearlGiftDtos.GiftReceipt> first = executor.submit(() -> {
                start.await();
                return giftService.gift(sender.getUsername(), request, key);
            });
            Future<PearlGiftDtos.GiftReceipt> second = executor.submit(() -> {
                start.await();
                return giftService.gift(sender.getUsername(), request, key);
            });
            start.countDown();
            assertEquals(first.get(20, TimeUnit.SECONDS).giftId(), second.get(20, TimeUnit.SECONDS).giftId());
        } finally {
            executor.shutdownNow();
        }

        assertEquals(300, wallets.findByUserIdAndCurrencyId(sender.getId(), CurrencyId.PLATFORM_CREDIT)
                .orElseThrow().getBalance());
        assertEquals(1, gifts.countBySenderUserId(sender.getId()));
        assertTrue(ledger.findByIdempotencyKey("pearl-gift:" + sender.getId() + ":" + key).isPresent());
    }

    @Test
    void senderIsDerivedFromAuthenticationAndUnauthenticatedSubmissionIsRejected() throws Exception {
        User sender = createUser(UserRole.READER);
        User other = createUser(UserRole.READER);
        User admin = createUser(UserRole.ADMIN);
        User author = createUser(UserRole.AUTHOR);
        fund(sender, admin, 200);
        String key = "identity-" + UUID.randomUUID();

        mvc.perform(post("/api/author-gifts").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .header("Idempotency-Key", key)
                        .contentType("application/json")
                        .content("{\"sourceType\":\"AUTHOR_PROFILE\",\"authorUsername\":\""
                                + author.getUsername() + "\",\"pearlQuantity\":1,\"senderUserId\":"
                                + other.getId() + "}"))
                .andExpect(status().isOk());

        PearlGift gift = gifts.findBySenderUserIdAndIdempotencyKey(sender.getId(), key).orElseThrow();
        assertEquals(sender.getId(), gift.getSenderUserId());
        assertTrue(gifts.findBySenderUserIdAndIdempotencyKey(other.getId(), key).isEmpty());
        mvc.perform(post("/api/author-gifts").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .contentType("application/json")
                        .content(profileRequest(author.getUsername(), 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_request"));
        mvc.perform(post("/api/author-gifts").with(csrf())
                        .header("Idempotency-Key", "anonymous-" + UUID.randomUUID())
                        .contentType("application/json")
                        .content(profileRequest(author.getUsername(), 1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void malformedAndMissingSourcesAreRejected() {
        User sender = createUser(UserRole.READER);
        assertThrows(PearlGiftException.class, () -> giftService.preview(sender.getUsername(),
                new PearlGiftDtos.GiftRequest(PearlGiftSourceType.NOVEL, BigDecimal.ONE, null, null, null)));
        assertThrows(PearlGiftException.class, () -> giftService.preview(sender.getUsername(),
                new PearlGiftDtos.GiftRequest(PearlGiftSourceType.AUTHOR_PROFILE, BigDecimal.ONE, " ", null, null)));
        assertThrows(PearlGiftException.class, () -> giftService.gift(sender.getUsername(),
                profileGiftRequest("missing-author", 1), "bad-key-" + UUID.randomUUID()));
    }

    @Test
    void fractionalPearlQuantitiesAreRejected() throws Exception {
        User sender = createUser(UserRole.READER);
        User author = createUser(UserRole.AUTHOR);
        mvc.perform(post("/api/author-gifts/preview").with(csrf())
                        .with(user(sender.getUsername()).roles("READER"))
                        .contentType("application/json")
                        .content("{\"sourceType\":\"AUTHOR_PROFILE\",\"authorUsername\":\""
                                + author.getUsername() + "\",\"pearlQuantity\":1.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_quantity"));
    }

    private User createUser(UserRole role) {
        String username = "pearl_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-password-hash");
        user.setRole(role);
        user.setEnabled(true);
        return users.saveAndFlush(user);
    }

    private Novel createNovel(String authorUsername, NovelStatus status) {
        Novel novel = new Novel();
        novel.setAuthorUsername(authorUsername);
        novel.setTitle("Pearl test novel");
        novel.setSourceLanguage(Language.ENGLISH);
        novel.setStatus(status);
        return novels.saveAndFlush(novel);
    }

    private Chapter createChapter(Long novelId, ChapterState state, ChapterAccessState accessState) {
        Chapter chapter = new Chapter();
        chapter.setNovelId(novelId);
        chapter.setChapterNumber("1");
        chapter.setState(state);
        chapter.setAccessState(accessState);
        chapter = chapters.saveAndFlush(chapter);

        ChapterEdition edition = new ChapterEdition();
        edition.setChapterId(chapter.getId());
        edition.setTitle("Chapter " + chapter.getChapterNumber());
        edition.setContent("<p>Released gift context.</p>");
        editions.saveAndFlush(edition);
        return chapter;
    }

    private void fund(User recipient, User admin, long amount) {
        credits.credit(recipient.getId(), admin.getUsername(), new WalletDtos.AdministrativeCreditRequest(
                amount, "seed-" + UUID.randomUUID(), WalletCreditReason.INTERNAL_TESTING, "Pearl gift test funds"));
    }

    private PearlGiftDtos.GiftRequest profileGiftRequest(String username, long quantity) {
        return new PearlGiftDtos.GiftRequest(PearlGiftSourceType.AUTHOR_PROFILE, BigDecimal.valueOf(quantity), username, null, null);
    }

    private PearlGiftDtos.GiftRequest novelGiftRequest(Long novelId, long quantity) {
        return new PearlGiftDtos.GiftRequest(PearlGiftSourceType.NOVEL, BigDecimal.valueOf(quantity), null, novelId, null);
    }

    private PearlGiftDtos.GiftRequest chapterGiftRequest(Long novelId, Long chapterId, long quantity) {
        return new PearlGiftDtos.GiftRequest(PearlGiftSourceType.CHAPTER, BigDecimal.valueOf(quantity), null, novelId, chapterId);
    }

    private String profileRequest(String username, long quantity) {
        return "{\"sourceType\":\"AUTHOR_PROFILE\",\"authorUsername\":\"" + username
                + "\",\"pearlQuantity\":" + quantity + "}";
    }

    private String novelRequest(Long novelId, long quantity) {
        return "{\"sourceType\":\"NOVEL\",\"novelId\":" + novelId
                + ",\"pearlQuantity\":" + quantity + "}";
    }
}
