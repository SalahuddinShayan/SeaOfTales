package com.seaoftales.content.service;

import com.seaoftales.content.dto.AdminPurchaseHistoryDtos;
import com.seaoftales.content.entity.ChapterEntitlement;
import com.seaoftales.content.entity.ChapterPurchase;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterEntitlementRepository;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminPurchaseHistoryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final ChapterPurchaseRepository purchases;
    private final ChapterEntitlementRepository entitlements;
    private final WalletLedgerRepository ledger;
    private final UserRepository users;
    private final NovelRepository novels;

    public AdminPurchaseHistoryService(ChapterPurchaseRepository purchases,
                                      ChapterEntitlementRepository entitlements,
                                      WalletLedgerRepository ledger, UserRepository users,
                                      NovelRepository novels) {
        this.purchases = purchases;
        this.entitlements = entitlements;
        this.ledger = ledger;
        this.users = users;
        this.novels = novels;
    }

    @Transactional(readOnly = true)
    public AdminPurchaseHistoryDtos.PageResponse<AdminPurchaseHistoryDtos.PurchaseItem> list(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }

        Page<ChapterPurchase> result = purchases.findByStatus("COMPLETED", PageRequest.of(page, size, NEWEST_FIRST));
        List<ChapterPurchase> rows = result.getContent();
        List<Long> buyerIds = rows.stream().map(ChapterPurchase::getBuyerUserId).distinct().toList();
        List<Long> novelIds = rows.stream().map(ChapterPurchase::getNovelId).distinct().toList();
        List<Long> ledgerIds = rows.stream().map(ChapterPurchase::getWalletLedgerEntryId).distinct().toList();
        List<Long> purchaseIds = rows.stream().map(ChapterPurchase::getId).toList();

        Map<Long, User> buyerById = users.findAllById(buyerIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Novel> novelById = novels.findAllById(novelIds).stream()
                .collect(Collectors.toMap(Novel::getId, Function.identity()));
        Map<Long, WalletLedgerEntry> ledgerById = ledgerIds.isEmpty() ? Map.of() : ledger.findByIdIn(ledgerIds).stream()
                .collect(Collectors.toMap(WalletLedgerEntry::getId, Function.identity()));
        Map<Long, ChapterEntitlement> entitlementByPurchaseId = purchaseIds.isEmpty() ? Map.of()
                : entitlements.findByPurchaseIdIn(purchaseIds).stream()
                        .collect(Collectors.toMap(ChapterEntitlement::getPurchaseId, Function.identity()));

        List<AdminPurchaseHistoryDtos.PurchaseItem> content = rows.stream()
                .map(row -> item(row, buyerById.get(row.getBuyerUserId()), novelById.get(row.getNovelId()),
                        ledgerById.get(row.getWalletLedgerEntryId()), entitlementByPurchaseId.get(row.getId())))
                .toList();
        return new AdminPurchaseHistoryDtos.PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private AdminPurchaseHistoryDtos.PurchaseItem item(ChapterPurchase purchase, User buyer, Novel novel,
                                                        WalletLedgerEntry entry, ChapterEntitlement entitlement) {
        AdminPurchaseHistoryDtos.Buyer buyerView = new AdminPurchaseHistoryDtos.Buyer(
                purchase.getBuyerUserId(), buyer == null ? null : buyer.getUsername(),
                buyer == null ? null : buyer.getEmail());
        AdminPurchaseHistoryDtos.LedgerReference ledgerView = entry == null ? null
                : new AdminPurchaseHistoryDtos.LedgerReference(entry.getId(), entry.getTransactionType(),
                        entry.getAmount(), entry.getCreatedAt());
        AdminPurchaseHistoryDtos.EntitlementReference entitlementView = entitlement == null ? null
                : new AdminPurchaseHistoryDtos.EntitlementReference(entitlement.getId());
        return new AdminPurchaseHistoryDtos.PurchaseItem(purchase.getId(), buyerView, purchase.getNovelId(),
                novel == null ? null : novel.getTitle(), purchase.getChapterId(), purchase.getChapterNumber(),
                purchase.getChapterTitle(), purchase.getAmountCharged(), purchase.getCurrencyId(),
                purchase.getStatus(), purchase.getCreatedAt(), purchase.getWalletLedgerEntryId(),
                ledgerView, entitlementView);
    }
}
