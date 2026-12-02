package com.seaoftales.content.dto;

import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.wallet.enums.WalletTransactionType;

import java.time.Instant;
import java.util.List;

public final class AdminGiftHistoryDtos {
    private AdminGiftHistoryDtos() { }

    public record PageResponse<T>(List<T> content, int page, int size,
                                  long totalElements, int totalPages) { }

    public record Person(Long id, String username) { }

    public record SourceContext(Long novelId, String novelTitle, Long chapterId,
                                String chapterNumber, String chapterTitle) { }

    public record LedgerReference(Long id, WalletTransactionType transactionType,
                                  long amount, Instant createdAt) { }

    public record GiftItem(Long id, Person sender, Person recipientAuthor,
                           long pearlQuantity, long seashellsSpent,
                           PearlGiftSourceType sourceType, SourceContext source,
                           Long walletLedgerEntryId, LedgerReference walletLedgerEntry,
                           Instant createdAt) { }
}
