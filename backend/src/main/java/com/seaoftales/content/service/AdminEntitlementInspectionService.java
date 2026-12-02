package com.seaoftales.content.service;

import com.seaoftales.content.dto.AdminEntitlementInspectionDtos;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.ChapterEntitlement;
import com.seaoftales.content.entity.ChapterPurchase;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminEntitlementInspectionService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("grantedAt"), Sort.Order.desc("id"));

    private final ChapterEntitlementRepository entitlements;
    private final ChapterPurchaseRepository purchases;
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;
    private final NovelRepository novels;
    private final UserRepository users;

    public AdminEntitlementInspectionService(ChapterEntitlementRepository entitlements,
                                             ChapterPurchaseRepository purchases,
                                             ChapterRepository chapters,
                                             ChapterEditionRepository editions,
                                             NovelRepository novels,
                                             UserRepository users) {
        this.entitlements = entitlements;
        this.purchases = purchases;
        this.chapters = chapters;
        this.editions = editions;
        this.novels = novels;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public AdminEntitlementInspectionDtos.PageResponse<AdminEntitlementInspectionDtos.EntitlementItem> list(
            int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }

        Page<ChapterEntitlement> result = entitlements.findAll(PageRequest.of(page, size, NEWEST_FIRST));
        List<ChapterEntitlement> rows = result.getContent();
        List<Long> buyerIds = rows.stream().map(ChapterEntitlement::getBuyerUserId).distinct().toList();
        List<Long> purchaseIds = rows.stream().map(ChapterEntitlement::getPurchaseId).distinct().toList();
        List<Long> chapterIds = rows.stream().map(ChapterEntitlement::getChapterId).distinct().toList();

        Map<Long, User> buyerById = users.findAllById(buyerIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, ChapterPurchase> purchaseById = purchaseIds.isEmpty() ? Map.of()
                : purchases.findAllById(purchaseIds).stream()
                        .collect(Collectors.toMap(ChapterPurchase::getId, Function.identity()));
        Map<Long, Chapter> chapterById = chapterIds.isEmpty() ? Map.of()
                : chapters.findAllById(chapterIds).stream()
                        .collect(Collectors.toMap(Chapter::getId, Function.identity()));

        List<Long> novelIds = new ArrayList<>();
        for (Chapter chapter : chapterById.values()) novelIds.add(chapter.getNovelId());
        for (ChapterPurchase purchase : purchaseById.values()) novelIds.add(purchase.getNovelId());
        List<Long> distinctNovelIds = novelIds.stream().distinct().toList();
        Map<Long, Novel> novelById = distinctNovelIds.isEmpty() ? Map.of()
                : novels.findAllById(distinctNovelIds).stream()
                        .collect(Collectors.toMap(Novel::getId, Function.identity()));

        Map<Long, ChapterEdition> currentEditionByChapterId = chapterIds.isEmpty() ? Map.of()
                : editions.findByChapterIdIn(chapterIds).stream()
                        .collect(Collectors.toMap(ChapterEdition::getChapterId, Function.identity(),
                                (first, second) -> first.getUpdatedAt().isAfter(second.getUpdatedAt())
                                        ? first : second));

        List<AdminEntitlementInspectionDtos.EntitlementItem> content = rows.stream()
                .map(row -> item(row, buyerById.get(row.getBuyerUserId()),
                        purchaseById.get(row.getPurchaseId()), chapterById.get(row.getChapterId()),
                        currentEditionByChapterId.get(row.getChapterId()), novelById))
                .toList();
        return new AdminEntitlementInspectionDtos.PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private AdminEntitlementInspectionDtos.EntitlementItem item(
            ChapterEntitlement entitlement, User buyer, ChapterPurchase purchase, Chapter chapter,
            ChapterEdition currentEdition, Map<Long, Novel> novelById) {
        Long novelId = chapter == null
                ? (purchase == null ? null : purchase.getNovelId())
                : chapter.getNovelId();
        Novel novel = lookup(novelById, novelId);
        boolean purchaseMatches = purchase != null
                && entitlement.getBuyerUserId().equals(purchase.getBuyerUserId())
                && entitlement.getChapterId().equals(purchase.getChapterId())
                && "COMPLETED".equals(purchase.getStatus());

        AdminEntitlementInspectionDtos.PurchaseContext purchaseContext = purchase == null ? null
                : new AdminEntitlementInspectionDtos.PurchaseContext(purchase.getId(), purchase.getNovelId(),
                        purchase.getChapterId(), purchase.getChapterNumber(), purchase.getChapterTitle(),
                        purchase.getStatus(), purchase.getAmountCharged(), purchase.getCurrencyId(),
                        purchase.getCreatedAt(), purchase.getEditionId(), purchase.getEditionVersion(),
                        purchase.getEditionUpdatedAt(), purchaseMatches);
        AdminEntitlementInspectionDtos.ChapterContext chapterContext = chapter == null ? null
                : new AdminEntitlementInspectionDtos.ChapterContext(chapter.getId(), chapter.getNovelId(),
                        chapter.getChapterNumber(), currentEdition == null ? null : currentEdition.getTitle(),
                        currentEdition == null ? null : currentEdition.getId(),
                        currentEdition == null ? null : currentEdition.getContentVersion(),
                        currentEdition == null ? null : currentEdition.getUpdatedAt());
        AdminEntitlementInspectionDtos.AccessExplanation explanation = explanation(
                entitlement, purchase, purchaseMatches);

        return new AdminEntitlementInspectionDtos.EntitlementItem(entitlement.getId(),
                new AdminEntitlementInspectionDtos.Buyer(entitlement.getBuyerUserId(),
                        buyer == null ? null : buyer.getUsername()),
                entitlement.getPurchaseId(), purchaseContext, novelId,
                novel == null ? null : new AdminEntitlementInspectionDtos.NovelContext(novel.getId(), novel.getTitle()),
                entitlement.getChapterId(), chapterContext, entitlement.getOriginalPrice(),
                entitlement.getReconciledPrice(), entitlement.getCumulativePriceCredits(),
                entitlement.getReconciledEditionId(), entitlement.getReconciledEditionVersion(),
                entitlement.getGrantedAt(), explanation);
    }

    private AdminEntitlementInspectionDtos.AccessExplanation explanation(
            ChapterEntitlement entitlement, ChapterPurchase purchase, boolean purchaseMatches) {
        if (purchase == null) {
            return new AdminEntitlementInspectionDtos.AccessExplanation("PURCHASE_MISSING",
                    "No purchase record was found for purchase ID #" + entitlement.getPurchaseId()
                            + ". The entitlement record alone does not confirm current reading access.");
        }
        if (!purchaseMatches) {
            return new AdminEntitlementInspectionDtos.AccessExplanation("PURCHASE_NOT_MATCHED",
                    "Purchase #" + purchase.getId()
                            + " is not a completed purchase for this same buyer and chapter."
                            + " This relationship does not confirm current reading access.");
        }
        return new AdminEntitlementInspectionDtos.AccessExplanation("COMPLETED_PURCHASE_MATCH",
                "Entitlement #" + entitlement.getId() + " is linked to completed purchase #"
                        + purchase.getId() + " for the same buyer and chapter. This records the purchase basis"
                        + " for Early Access, but does not guarantee current readability.");
    }

    private <T> T lookup(Map<Long, T> rows, Long id) {
        return id == null ? null : rows.get(id);
    }
}
