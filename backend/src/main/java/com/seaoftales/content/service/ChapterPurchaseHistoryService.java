package com.seaoftales.content.service;

import com.seaoftales.content.dto.ChapterPurchaseHistoryDtos;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterPurchaseRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.service.WalletException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ChapterPurchaseHistoryService {
    private static final int MAX_PAGE_SIZE = 50;

    private final UserRepository users;
    private final ChapterPurchaseRepository purchases;
    private final NovelRepository novels;
    private final ChapterAccessPolicy accessPolicy;

    public ChapterPurchaseHistoryService(UserRepository users, ChapterPurchaseRepository purchases,
                                         NovelRepository novels, ChapterAccessPolicy accessPolicy) {
        this.users = users;
        this.purchases = purchases;
        this.novels = novels;
        this.accessPolicy = accessPolicy;
    }

    @Transactional(readOnly = true)
    public ChapterPurchaseHistoryDtos.PurchasePage history(String username, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw WalletException.badRequest("Invalid purchase history pagination.");
        }
        Long userId = users.findByUsername(username).map(user -> user.getId())
                .orElseThrow(WalletException::notFound);
        var result = purchases.findByBuyerUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size));
        Map<Long, Novel> novelById = novels.findAllById(result.getContent().stream()
                        .map(purchase -> purchase.getNovelId()).distinct().toList())
                .stream().collect(Collectors.toMap(Novel::getId, Function.identity()));
        var content = result.getContent().stream().map(purchase -> {
            Novel novel = novelById.get(purchase.getNovelId());
            boolean readable = accessPolicy.canReadChapter(purchase.getChapterId(), userId);
            return new ChapterPurchaseHistoryDtos.PurchaseItem(purchase.getId(), purchase.getNovelId(),
                    novel == null ? "Novel unavailable" : novel.getTitle(), purchase.getChapterId(),
                    purchase.getChapterNumber(), purchase.getChapterTitle(), purchase.getCreatedAt(),
                    purchase.getAmountCharged(), purchase.getCurrencyId().name(), purchase.getStatus(), readable);
        }).toList();
        return new ChapterPurchaseHistoryDtos.PurchasePage(content, page, size,
                result.getTotalElements(), result.getTotalPages());
    }
}
