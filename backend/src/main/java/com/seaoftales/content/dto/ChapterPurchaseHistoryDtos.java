package com.seaoftales.content.dto;

import java.time.Instant;
import java.util.List;

public final class ChapterPurchaseHistoryDtos {
    private ChapterPurchaseHistoryDtos() { }

    public record PurchaseItem(Long id, Long novelId, String novelTitle, Long chapterId,
                               String chapterNumber, String chapterTitle, Instant purchasedAt,
                               long amountPaid, String currencyId, String status, boolean readable) { }

    public record PurchasePage(List<PurchaseItem> content, int page, int size,
                               long totalElements, int totalPages) { }
}
