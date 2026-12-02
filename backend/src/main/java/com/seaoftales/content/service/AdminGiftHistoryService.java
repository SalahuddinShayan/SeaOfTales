package com.seaoftales.content.service;

import com.seaoftales.content.dto.AdminGiftHistoryDtos;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.WalletTransactionType;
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
public class AdminGiftHistoryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final PearlGiftRepository gifts;
    private final UserRepository users;
    private final NovelRepository novels;
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;
    private final WalletLedgerRepository ledger;

    public AdminGiftHistoryService(PearlGiftRepository gifts, UserRepository users,
                                   NovelRepository novels, ChapterRepository chapters,
                                   ChapterEditionRepository editions, WalletLedgerRepository ledger) {
        this.gifts = gifts;
        this.users = users;
        this.novels = novels;
        this.chapters = chapters;
        this.editions = editions;
        this.ledger = ledger;
    }

    @Transactional(readOnly = true)
    public AdminGiftHistoryDtos.PageResponse<AdminGiftHistoryDtos.GiftItem> list(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }

        Page<PearlGift> result = gifts.findAll(PageRequest.of(page, size, NEWEST_FIRST));
        List<PearlGift> rows = result.getContent();
        List<Long> userIds = rows.stream()
                .flatMap(gift -> java.util.stream.Stream.of(gift.getSenderUserId(), gift.getRecipientAuthorUserId()))
                .distinct().toList();
        List<Long> novelIds = rows.stream().map(PearlGift::getNovelId).filter(java.util.Objects::nonNull).distinct().toList();
        List<Long> chapterIds = rows.stream().map(PearlGift::getChapterId).filter(java.util.Objects::nonNull).distinct().toList();
        List<Long> ledgerIds = rows.stream().map(PearlGift::getWalletLedgerEntryId).distinct().toList();

        Map<Long, User> userById = userIds.isEmpty() ? Map.of() : users.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Novel> novelById = novelIds.isEmpty() ? Map.of() : novels.findAllById(novelIds).stream()
                .collect(Collectors.toMap(Novel::getId, Function.identity()));
        Map<Long, Chapter> chapterById = chapterIds.isEmpty() ? Map.of() : chapters.findAllById(chapterIds).stream()
                .collect(Collectors.toMap(Chapter::getId, Function.identity()));
        Map<Long, ChapterEdition> editionByChapterId = chapterIds.isEmpty() ? Map.of() : editions.findByChapterIdIn(chapterIds).stream()
                .collect(Collectors.toMap(ChapterEdition::getChapterId, Function.identity(),
                        (first, second) -> first.getUpdatedAt().isAfter(second.getUpdatedAt()) ? first : second));
        Map<Long, WalletLedgerEntry> ledgerById = ledgerIds.isEmpty() ? Map.of() : ledger.findByIdIn(ledgerIds).stream()
                .collect(Collectors.toMap(WalletLedgerEntry::getId, Function.identity()));

        List<AdminGiftHistoryDtos.GiftItem> content = rows.stream()
                .map(gift -> item(gift, lookup(userById, gift.getSenderUserId()),
                        lookup(userById, gift.getRecipientAuthorUserId()), lookup(novelById, gift.getNovelId()),
                        lookup(chapterById, gift.getChapterId()), lookup(editionByChapterId, gift.getChapterId()),
                        ledgerById.get(gift.getWalletLedgerEntryId())))
                .toList();
        return new AdminGiftHistoryDtos.PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private AdminGiftHistoryDtos.GiftItem item(PearlGift gift, User sender, User recipient,
                                                Novel novel, Chapter chapter, ChapterEdition edition,
                                                WalletLedgerEntry ledgerEntry) {
        AdminGiftHistoryDtos.Person senderView = person(gift.getSenderUserId(), sender);
        AdminGiftHistoryDtos.Person recipientView = person(gift.getRecipientAuthorUserId(), recipient);

        boolean novelSource = gift.getSourceType() == PearlGiftSourceType.NOVEL
                || gift.getSourceType() == PearlGiftSourceType.CHAPTER;
        boolean chapterSource = gift.getSourceType() == PearlGiftSourceType.CHAPTER;
        boolean chapterMatchesNovel = chapter != null && gift.getNovelId() != null
                && gift.getNovelId().equals(chapter.getNovelId());
        AdminGiftHistoryDtos.SourceContext source = new AdminGiftHistoryDtos.SourceContext(
                gift.getNovelId(), novelSource && novel != null ? novel.getTitle() : null,
                gift.getChapterId(), chapterSource && chapterMatchesNovel ? chapter.getChapterNumber() : null,
                chapterSource && chapterMatchesNovel && edition != null ? edition.getTitle() : null);

        boolean ledgerMatches = ledgerEntry != null
                && gift.getSenderUserId().equals(ledgerEntry.getUserId())
                && ledgerEntry.getTransactionType() == WalletTransactionType.PEARL_GIFT_DEBIT
                && ledgerEntry.getAmount() == -gift.getSeashellsSpent();
        AdminGiftHistoryDtos.LedgerReference ledgerView = ledgerMatches
                ? new AdminGiftHistoryDtos.LedgerReference(ledgerEntry.getId(), ledgerEntry.getTransactionType(),
                        ledgerEntry.getAmount(), ledgerEntry.getCreatedAt())
                : null;

        return new AdminGiftHistoryDtos.GiftItem(gift.getId(), senderView, recipientView,
                gift.getPearlQuantity(), gift.getSeashellsSpent(), gift.getSourceType(), source,
                gift.getWalletLedgerEntryId(), ledgerView, gift.getCreatedAt());
    }

    private AdminGiftHistoryDtos.Person person(Long id, User user) {
        return new AdminGiftHistoryDtos.Person(id, user == null ? null : user.getUsername());
    }

    private <T> T lookup(Map<Long, T> records, Long id) {
        return id == null ? null : records.get(id);
    }
}
