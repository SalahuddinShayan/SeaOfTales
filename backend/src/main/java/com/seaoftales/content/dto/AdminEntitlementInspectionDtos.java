package com.seaoftales.content.dto;

import com.seaoftales.wallet.enums.CurrencyId;

import java.time.Instant;
import java.util.List;

public final class AdminEntitlementInspectionDtos {
    private AdminEntitlementInspectionDtos() { }

    public record PageResponse<T>(List<T> content, int page, int size,
                                  long totalElements, int totalPages) { }

    public record Buyer(Long id, String username) { }

    public record NovelContext(Long id, String title) { }

    public record ChapterContext(Long id, Long novelId, String chapterNumber, String currentTitle,
                                 Long currentEditionId, Long currentEditionVersion,
                                 Instant currentEditionUpdatedAt) { }

    public record PurchaseContext(Long id, Long novelId, Long chapterId, String chapterNumber,
                                  String chapterTitle, String status, long amountCharged,
                                  CurrencyId currencyId, Instant createdAt, Long editionId,
                                  long editionVersion, Instant editionUpdatedAt,
                                  boolean matchesEntitlement) { }

    public record AccessExplanation(String basis, String message) { }

    public record EntitlementItem(Long id, Buyer buyer, Long purchaseId, PurchaseContext purchase,
                                  Long novelId, NovelContext novel, Long chapterId,
                                  ChapterContext chapter, long originalPrice, long reconciledPrice,
                                  long cumulativePriceCredits, Long reconciledEditionId,
                                  long reconciledEditionVersion, Instant grantedAt,
                                  AccessExplanation accessExplanation) { }
}
