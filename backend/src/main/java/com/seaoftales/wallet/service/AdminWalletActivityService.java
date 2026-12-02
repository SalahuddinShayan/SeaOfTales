package com.seaoftales.wallet.service;

import com.seaoftales.content.entity.ChapterPurchase;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.AdminWalletActivityDtos;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.WalletTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminWalletActivityService {
    private static final int MAX_PAGE_SIZE = 100;

    private final WalletLedgerQueryService ledger;
    private final UserRepository users;
    private final ChapterPurchaseRepository purchases;
    private final PearlGiftRepository gifts;

    public AdminWalletActivityService(WalletLedgerQueryService ledger, UserRepository users,
                                      ChapterPurchaseRepository purchases, PearlGiftRepository gifts) {
        this.ledger = ledger;
        this.users = users;
        this.purchases = purchases;
        this.gifts = gifts;
    }

    @Transactional(readOnly = true)
    public AdminWalletActivityDtos.PageResponse<AdminWalletActivityDtos.ActivityItem> list(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }

        Page<WalletLedgerEntry> result = ledger.pageAll(page, size);
        List<WalletLedgerEntry> rows = result.getContent();
        List<Long> ledgerIds = rows.stream().map(WalletLedgerEntry::getId).toList();
        List<Long> userIds = rows.stream()
                .flatMap(entry -> java.util.stream.Stream.of(entry.getUserId(), entry.getActorUserId()))
                .filter(java.util.Objects::nonNull).distinct().toList();

        Map<Long, User> userById = userIds.isEmpty() ? Map.of() : users.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, ChapterPurchase> purchaseByLedgerId = ledgerIds.isEmpty() ? Map.of()
                : purchases.findByWalletLedgerEntryIdIn(ledgerIds).stream()
                        .collect(Collectors.toMap(ChapterPurchase::getWalletLedgerEntryId, Function.identity()));
        Map<Long, PearlGift> giftByLedgerId = ledgerIds.isEmpty() ? Map.of()
                : gifts.findByWalletLedgerEntryIdIn(ledgerIds).stream()
                        .collect(Collectors.toMap(PearlGift::getWalletLedgerEntryId, Function.identity()));

        List<AdminWalletActivityDtos.ActivityItem> content = rows.stream()
                .map(entry -> item(entry, lookup(userById, entry.getUserId()),
                        lookup(userById, entry.getActorUserId()),
                        lookup(purchaseByLedgerId, entry.getId()), lookup(giftByLedgerId, entry.getId())))
                .toList();
        return new AdminWalletActivityDtos.PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private AdminWalletActivityDtos.ActivityItem item(WalletLedgerEntry entry, User owner, User actor,
                                                       ChapterPurchase purchase, PearlGift gift) {
        boolean purchaseMatches = purchase != null
                && entry.getTransactionType() == WalletTransactionType.CHAPTER_PURCHASE_DEBIT
                && entry.getUserId().equals(purchase.getBuyerUserId());
        boolean giftMatches = gift != null
                && entry.getTransactionType() == WalletTransactionType.PEARL_GIFT_DEBIT
                && entry.getUserId().equals(gift.getSenderUserId());

        AdminWalletActivityDtos.PurchaseReference purchaseReference = purchaseMatches
                ? new AdminWalletActivityDtos.PurchaseReference(purchase.getId(), purchase.getStatus()) : null;
        AdminWalletActivityDtos.GiftReference giftReference = giftMatches
                ? new AdminWalletActivityDtos.GiftReference(gift.getId(), gift.getSourceType(),
                        gift.getNovelId(), gift.getChapterId()) : null;

        return new AdminWalletActivityDtos.ActivityItem(entry.getId(), entry.getWalletId(), person(owner, entry.getUserId()),
                entry.getTransactionType(), entry.getAmount(), entry.getCurrencyId(), entry.getBalanceAfter(),
                entry.getCreatedAt(), entry.getActorUserId() == null
                        || entry.getActorUserId().equals(entry.getUserId())
                        ? null : person(actor, entry.getActorUserId()),
                entry.getCreditReason(), entry.getCreditNote(),
                purchaseReference == null ? null : purchaseReference.id(), purchaseReference,
                giftReference == null ? null : giftReference.id(), giftReference);
    }

    private AdminWalletActivityDtos.Person person(User user, Long id) {
        return new AdminWalletActivityDtos.Person(id, user == null ? null : user.getUsername(),
                user == null ? null : user.getRole());
    }

    private <T> T lookup(Map<Long, T> records, Long id) {
        return id == null ? null : records.get(id);
    }
}
