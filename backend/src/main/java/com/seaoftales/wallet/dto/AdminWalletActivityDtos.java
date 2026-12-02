package com.seaoftales.wallet.dto;

import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.enums.WalletTransactionType;

import java.time.Instant;
import java.util.List;

public final class AdminWalletActivityDtos {
    private AdminWalletActivityDtos() { }

    public record PageResponse<T>(List<T> content, int page, int size,
                                  long totalElements, int totalPages) { }

    public record Person(Long id, String username, UserRole role) { }

    public record PurchaseReference(Long id, String status) { }

    public record GiftReference(Long id, PearlGiftSourceType sourceType,
                                Long novelId, Long chapterId) { }

    public record ActivityItem(Long id, Long walletId, Person owner, WalletTransactionType transactionType,
                               long amount, CurrencyId currencyId, long balanceAfter, Instant createdAt,
                               Person actor, WalletCreditReason creditReason, String creditNote,
                               Long relatedPurchaseId, PurchaseReference purchase,
                               Long relatedGiftId, GiftReference gift) { }
}
