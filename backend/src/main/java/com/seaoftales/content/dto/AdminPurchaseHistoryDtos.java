package com.seaoftales.content.dto;

import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;

import java.time.Instant;
import java.util.List;

public final class AdminPurchaseHistoryDtos {
    private AdminPurchaseHistoryDtos() { }

    public record PageResponse<T>(List<T> content, int page, int size,
                                  long totalElements, int totalPages) { }

    public record Buyer(Long id, String username, String email) { }

    public record LedgerReference(Long id, WalletTransactionType transactionType,
                                  long amount, Instant createdAt) { }

    public record EntitlementReference(Long id) { }

    public record PurchaseItem(Long id, Buyer buyer, Long novelId, String novelTitle,
                               Long chapterId, String chapterNumber, String chapterTitle,
                               long amountCharged, CurrencyId currencyId, String status,
                               Instant createdAt, Long walletLedgerEntryId,
                               LedgerReference walletLedgerEntry,
                               EntitlementReference entitlement) { }
}
