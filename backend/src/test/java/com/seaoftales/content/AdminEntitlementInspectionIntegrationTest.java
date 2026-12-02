package com.seaoftales.content;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.ChapterEntitlement;
import com.seaoftales.content.entity.ChapterPurchase;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.enums.CurrencyId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminEntitlementInspectionIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterEditionRepository editions;
    @Autowired private ChapterPurchaseRepository purchases;
    @Autowired private ChapterEntitlementRepository entitlements;

    @Test
    void adminCanPageNewestFirstWithPurchaseChapterAndEditionContextWithoutSensitiveFields() throws Exception {
        User firstBuyer = createUser();
        User secondBuyer = createUser();
        Novel novel = novel();
        Chapter chapter = chapter(novel.getId(), "12");
        ChapterEdition edition = edition(chapter.getId(), "Current edition title");
        ChapterPurchase firstPurchase = purchase(firstBuyer, novel, chapter, 71L, 71L,
                "Purchased title snapshot", 2L);
        ChapterPurchase secondPurchase = purchase(secondBuyer, novel, chapter, 72L, 72L,
                "Purchased title snapshot", 4L);
        ChapterEntitlement first = entitlement(firstBuyer, chapter, firstPurchase.getId(), 6L, 71L, 3L);
        ChapterEntitlement second = entitlement(secondBuyer, chapter, secondPurchase.getId(), 8L, 72L, 5L);

        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_admin").roles("ADMIN"))
                        .param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].id").value(second.getId()))
                .andExpect(jsonPath("$.content[0].buyer.id").value(secondBuyer.getId()))
                .andExpect(jsonPath("$.content[0].buyer.username").value(secondBuyer.getUsername()))
                .andExpect(jsonPath("$.content[0].purchaseId").value(secondPurchase.getId()))
                .andExpect(jsonPath("$.content[0].purchase.id").value(secondPurchase.getId()))
                .andExpect(jsonPath("$.content[0].purchase.matchesEntitlement").value(true))
                .andExpect(jsonPath("$.content[0].purchase.status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].purchase.amountCharged").value(8))
                .andExpect(jsonPath("$.content[0].purchase.currencyId").value("PLATFORM_CREDIT"))
                .andExpect(jsonPath("$.content[0].purchase.chapterTitle").value("Purchased title snapshot"))
                .andExpect(jsonPath("$.content[0].purchase.editionId").value(72))
                .andExpect(jsonPath("$.content[0].purchase.editionVersion").value(4))
                .andExpect(jsonPath("$.content[0].novel.id").value(novel.getId()))
                .andExpect(jsonPath("$.content[0].novel.title").value(novel.getTitle()))
                .andExpect(jsonPath("$.content[0].chapter.id").value(chapter.getId()))
                .andExpect(jsonPath("$.content[0].chapter.chapterNumber").value("12"))
                .andExpect(jsonPath("$.content[0].chapter.currentTitle").value(edition.getTitle()))
                .andExpect(jsonPath("$.content[0].chapter.currentEditionVersion").value(1))
                .andExpect(jsonPath("$.content[0].reconciledEditionId").value(72))
                .andExpect(jsonPath("$.content[0].reconciledEditionVersion").value(5))
                .andExpect(jsonPath("$.content[0].grantedAt").exists())
                .andExpect(jsonPath("$.content[0].accessExplanation.basis").value("COMPLETED_PURCHASE_MATCH"))
                .andExpect(jsonPath("$.content[0].accessExplanation.message").value(
                        org.hamcrest.Matchers.containsString("does not guarantee current readability")))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].buyer.email").doesNotExist())
                .andExpect(jsonPath("$.content[0].purchase.idempotencyKey").doesNotExist())
                .andExpect(jsonPath("$.content[0].purchase.contentHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].reconciledVersion").doesNotExist());

        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_admin").roles("ADMIN"))
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(first.getId()))
                .andExpect(jsonPath("$.content[0].purchase.id").value(firstPurchase.getId()));
    }

    @Test
    void missingPurchaseChapterAndNovelRowsPreserveEntitlementIdentifiers() throws Exception {
        User buyer = createUser();
        long missingChapterId = Long.MAX_VALUE;
        long missingPurchaseId = Long.MAX_VALUE;
        ChapterEntitlement entitlement = entitlements.saveAndFlush(new ChapterEntitlement(
                buyer.getId(), missingChapterId, missingPurchaseId, 9, 81L, 6L, "private-content-hash"));

        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(entitlement.getId()))
                .andExpect(jsonPath("$.content[0].buyer.id").value(buyer.getId()))
                .andExpect(jsonPath("$.content[0].purchaseId").value(missingPurchaseId))
                .andExpect(jsonPath("$.content[0].purchase").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].chapterId").value(missingChapterId))
                .andExpect(jsonPath("$.content[0].chapter").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].novel").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].accessExplanation.basis").value("PURCHASE_MISSING"))
                .andExpect(jsonPath("$.content[0].accessExplanation.message").value(
                        org.hamcrest.Matchers.containsString("does not confirm current reading access")))
                .andExpect(jsonPath("$.content[0].reconciledEditionId").value(81))
                .andExpect(jsonPath("$.content[0].reconciledEditionVersion").value(6))
                .andExpect(jsonPath("$.content[0].reconciledVersion").doesNotExist());
    }

    @Test
    void completedPurchaseForAnotherBuyerDoesNotExplainThisEntitlement() throws Exception {
        User entitlementBuyer = createUser();
        User purchaseBuyer = createUser();
        Novel novel = novel();
        Chapter chapter = chapter(novel.getId(), "13");
        ChapterPurchase purchase = purchase(purchaseBuyer, novel, chapter, 73L, 73L,
                "Other buyer snapshot", 1L);
        ChapterEntitlement entitlement = entitlement(entitlementBuyer, chapter, purchase.getId(), 8L, 73L, 1L);

        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].purchase.status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].purchase.matchesEntitlement").value(false))
                .andExpect(jsonPath("$.content[0].purchaseId").value(purchase.getId()))
                .andExpect(jsonPath("$.content[0].id").value(entitlement.getId()))
                .andExpect(jsonPath("$.content[0].accessExplanation.basis").value("PURCHASE_NOT_MATCHED"));
    }

    @Test
    void emptyResultsArePagedAndNonAdminAccessIsRejected() throws Exception {
        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_reader").roles("READER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/entitlements").with(user("entitlement_admin").roles("ADMIN"))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    private User createUser() {
        String username = "entitlement_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-only-sensitive-hash");
        user.setRole(UserRole.READER);
        return users.saveAndFlush(user);
    }

    private Novel novel() {
        Novel novel = new Novel();
        novel.setAuthorUsername("test_author");
        novel.setTitle("Entitlement audit novel " + UUID.randomUUID());
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setStatus(NovelStatus.ONGOING);
        return novels.saveAndFlush(novel);
    }

    private Chapter chapter(Long novelId, String number) {
        Chapter chapter = new Chapter();
        chapter.setNovelId(novelId);
        chapter.setChapterNumber(number);
        chapter.setState(ChapterState.EDITED);
        chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL);
        return chapters.saveAndFlush(chapter);
    }

    private ChapterEdition edition(Long chapterId, String title) {
        ChapterEdition edition = new ChapterEdition();
        edition.setChapterId(chapterId);
        edition.setTitle(title);
        edition.setContent("Current finalized chapter content.");
        edition.incrementContentVersion();
        return editions.saveAndFlush(edition);
    }

    private ChapterEntitlement entitlement(User buyer, Chapter chapter, long purchaseId,
                                           long price, long editionId, long editionVersion) {
        return entitlements.saveAndFlush(new ChapterEntitlement(buyer.getId(), chapter.getId(), purchaseId,
                price, editionId, editionVersion, "private-entitlement-content-hash"));
    }

    private ChapterPurchase purchase(User buyer, Novel novel, Chapter chapter, long ledgerId,
                                     long editionId, String titleSnapshot, long editionVersion) {
        return purchases.saveAndFlush(new ChapterPurchase(buyer.getId(), chapter.getId(), novel.getId(),
                chapter.getChapterNumber(), titleSnapshot, editionId, editionVersion, Instant.now(),
                "private-purchase-content-hash", 8, CurrencyId.PLATFORM_CREDIT,
                9000L + ledgerId, "admin-entitlement-" + UUID.randomUUID()));
    }
}
