package com.seaoftales.content.service;

import com.seaoftales.content.dto.PearlGiftDtos;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.ChapterEdition;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.entity.PearlGift;
import com.seaoftales.content.enums.ChapterAccessState;
import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.PearlGiftSourceType;
import com.seaoftales.content.repository.ChapterEditionRepository;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.repository.PearlGiftRepository;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.service.WalletException;
import com.seaoftales.wallet.service.WalletOperationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PearlGiftService {
    public static final long PEARL_PRICE_IN_SEASHELLS = 100L;

    private final UserRepository users;
    private final NovelRepository novels;
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;
    private final PearlGiftRepository gifts;
    private final WalletAccountRepository wallets;
    private final WalletOperationService wallet;

    public PearlGiftService(UserRepository users, NovelRepository novels, ChapterRepository chapters,
                            ChapterEditionRepository editions, PearlGiftRepository gifts,
                            WalletAccountRepository wallets, WalletOperationService wallet) {
        this.users = users;
        this.novels = novels;
        this.chapters = chapters;
        this.editions = editions;
        this.gifts = gifts;
        this.wallets = wallets;
        this.wallet = wallet;
    }

    @Transactional(readOnly = true)
    public PearlGiftDtos.GiftPreview preview(String username, PearlGiftDtos.GiftRequest request) {
        validateRequest(request);
        long quantity = quantity(request);
        User sender = users.findByUsername(username)
                .orElseThrow(() -> PearlGiftException.notFound("sender_not_found", "The signed-in user could not be found."));
        ResolvedSource source = resolveSource(request, false);
        rejectSelfGift(sender, source.author());
        return new PearlGiftDtos.GiftPreview(source.author().getUsername(), source.details(),
                PEARL_PRICE_IN_SEASHELLS, quantity, totalCost(quantity),
                wallets.findByUserIdAndCurrencyId(sender.getId(), CurrencyId.PLATFORM_CREDIT)
                        .map(account -> account.getBalance()).orElse(0L));
    }

    @Transactional
    public PearlGiftDtos.GiftReceipt gift(String username, PearlGiftDtos.GiftRequest request,
                                          String idempotencyKey) {
        validateRequest(request);
        validateIdempotencyKey(idempotencyKey);
        long quantity = quantity(request);
        long cost = totalCost(quantity);
        User sender = users.findByUsername(username)
                .orElseThrow(() -> PearlGiftException.notFound("sender_not_found", "The signed-in user could not be found."));

        PearlGift existing = gifts.findBySenderUserIdAndIdempotencyKey(sender.getId(), idempotencyKey)
                .orElse(null);
        if (existing != null) {
            if (!matches(existing, request)) {
                throw PearlGiftException.conflict("idempotency_conflict",
                        "This idempotency key was already used for a different gift.");
            }
            return existingReceipt(existing);
        }

        ResolvedSource source = resolveSource(request, true);
        sender = users.findByUsernameForUpdate(username)
                .orElseThrow(() -> PearlGiftException.notFound("sender_not_found", "The signed-in user could not be found."));
        existing = gifts.findBySenderAndKeyForUpdate(sender.getId(), idempotencyKey).orElse(null);
        if (existing != null) {
            if (!matches(existing, request)) {
                throw PearlGiftException.conflict("idempotency_conflict",
                        "This idempotency key was already used for a different gift.");
            }
            return existingReceipt(existing);
        }
        rejectSelfGift(sender, source.author());
        String ledgerKey = "pearl-gift:" + sender.getId() + ":" + idempotencyKey;
        var debit = wallet.pearlGiftDebit(sender.getId(), cost, ledgerKey);
        PearlGift gift = gifts.saveAndFlush(new PearlGift(sender.getId(), source.author().getId(),
                quantity, cost, request.sourceType(), source.novelId(), source.chapterId(),
                debit.ledgerEntryId(), idempotencyKey));
        return receipt(gift, source, debit.resultingBalance());
    }

    private ResolvedSource resolveSource(PearlGiftDtos.GiftRequest request, boolean lockChapter) {
        return switch (request.sourceType()) {
            case AUTHOR_PROFILE -> resolveProfile(request.authorUsername());
            case NOVEL -> resolveNovel(request.novelId());
            case CHAPTER -> resolveChapter(request.novelId(), request.chapterId(), lockChapter);
        };
    }

    private ResolvedSource resolveProfile(String username) {
        User author = users.findByUsername(username.strip())
                .filter(user -> user.getRole() == UserRole.AUTHOR)
                .orElseThrow(() -> PearlGiftException.notFound("author_not_found", "The author was not found."));
        return new ResolvedSource(author, null, null,
                new PearlGiftDtos.GiftSource(PearlGiftSourceType.AUTHOR_PROFILE, null, null, null, null, null));
    }

    private ResolvedSource resolveNovel(Long novelId) {
        Novel novel = novels.findById(novelId)
                .orElseThrow(() -> PearlGiftException.notFound("novel_not_found", "The novel was not found."));
        User author = resolveNovelAuthor(novel);
        return new ResolvedSource(author, novel.getId(), null,
                new PearlGiftDtos.GiftSource(PearlGiftSourceType.NOVEL, novel.getId(), novel.getTitle(),
                        null, null, null));
    }

    private ResolvedSource resolveChapter(Long suppliedNovelId, Long chapterId, boolean lockChapter) {
        Chapter chapter = (lockChapter ? chapters.findByIdForUpdate(chapterId) : chapters.findById(chapterId))
                .orElseThrow(() -> PearlGiftException.notFound("chapter_not_found", "The chapter was not found."));
        if (suppliedNovelId != null && !suppliedNovelId.equals(chapter.getNovelId())) {
            throw PearlGiftException.badRequest("source_mismatch", "The chapter does not belong to the supplied novel.");
        }
        ChapterAccessState accessState = ChapterAccessPolicy.accessStateFor(chapter.getState(), chapter.getAccessState());
        if (accessState != ChapterAccessState.RELEASED || chapter.isTemporarilyUnavailable()) {
            throw PearlGiftException.conflict("chapter_not_released", "Only released chapters can be used as gift context.");
        }
        Novel novel = novels.findById(chapter.getNovelId())
                .orElseThrow(() -> PearlGiftException.notFound("novel_not_found", "The chapter's novel was not found."));
        User author = resolveNovelAuthor(novel);
        ChapterEdition edition = editions.findByChapterId(chapter.getId())
                .filter(row -> !ChapterPricing.isWhitespaceOnly(row.getTitle()))
                .orElseThrow(() -> PearlGiftException.conflict("chapter_unavailable", "The released chapter has no valid edition."));
        try {
            ChapterPricing.characterCount(edition.getContent());
        } catch (IllegalArgumentException | ArithmeticException invalidContent) {
            throw PearlGiftException.conflict("chapter_unavailable", "The released chapter has no valid edition.");
        }
        return new ResolvedSource(author, novel.getId(), chapter.getId(),
                new PearlGiftDtos.GiftSource(PearlGiftSourceType.CHAPTER, novel.getId(), novel.getTitle(),
                        chapter.getId(), chapter.getChapterNumber(), edition.getTitle()));
    }

    private User resolveNovelAuthor(Novel novel) {
        return users.findByUsername(novel.getAuthorUsername())
                .filter(user -> user.getRole() == UserRole.AUTHOR)
                .orElseThrow(() -> PearlGiftException.conflict("invalid_author_relationship",
                        "The source is not associated with a valid author."));
    }

    private PearlGiftDtos.GiftReceipt existingReceipt(PearlGift gift) {
        User author = users.findById(gift.getRecipientAuthorUserId())
                .orElseThrow(() -> PearlGiftException.notFound("author_not_found", "The author was not found."));
        PearlGiftDtos.GiftSource source;
        if (gift.getSourceType() == PearlGiftSourceType.AUTHOR_PROFILE) {
            source = new PearlGiftDtos.GiftSource(gift.getSourceType(), null, null, null, null, null);
        } else {
            Novel novel = novels.findById(gift.getNovelId())
                    .orElseThrow(() -> PearlGiftException.notFound("novel_not_found", "The gift's novel was not found."));
            if (gift.getSourceType() == PearlGiftSourceType.NOVEL) {
                source = new PearlGiftDtos.GiftSource(gift.getSourceType(), novel.getId(), novel.getTitle(),
                        null, null, null);
            } else {
                Chapter chapter = chapters.findById(gift.getChapterId())
                        .orElseThrow(() -> PearlGiftException.notFound("chapter_not_found", "The gift's chapter was not found."));
                ChapterEdition edition = editions.findByChapterId(chapter.getId()).orElse(null);
                source = new PearlGiftDtos.GiftSource(gift.getSourceType(), novel.getId(), novel.getTitle(),
                        chapter.getId(), chapter.getChapterNumber(), edition == null ? null : edition.getTitle());
            }
        }
        long balance = wallets.findByUserIdAndCurrencyId(gift.getSenderUserId(), CurrencyId.PLATFORM_CREDIT)
                .map(account -> account.getBalance()).orElse(0L);
        return receipt(gift, author.getUsername(), source, balance);
    }

    private PearlGiftDtos.GiftReceipt receipt(PearlGift gift, ResolvedSource source, long balance) {
        return receipt(gift, source.author().getUsername(), source.details(), balance);
    }

    private PearlGiftDtos.GiftReceipt receipt(PearlGift gift, String authorUsername,
                                              PearlGiftDtos.GiftSource source, long balance) {
        return new PearlGiftDtos.GiftReceipt(gift.getId(), authorUsername, source,
                gift.getPearlQuantity(), gift.getSeashellsSpent(), balance, gift.getCreatedAt());
    }

    private boolean matches(PearlGift existing, PearlGiftDtos.GiftRequest request) {
        if (existing.getPearlQuantity() != quantity(request)
                || existing.getSourceType() != request.sourceType()) return false;
        return switch (request.sourceType()) {
            case AUTHOR_PROFILE -> users.findById(existing.getRecipientAuthorUserId())
                    .map(author -> author.getUsername().equalsIgnoreCase(request.authorUsername().strip()))
                    .orElse(false);
            case NOVEL -> existing.getNovelId().equals(request.novelId());
            case CHAPTER -> existing.getChapterId().equals(request.chapterId())
                    && (request.novelId() == null || existing.getNovelId().equals(request.novelId()));
        };
    }

    private void validateRequest(PearlGiftDtos.GiftRequest request) {
        if (request == null || request.sourceType() == null) {
            throw PearlGiftException.badRequest("invalid_gift", "A source and positive Pearl quantity are required.");
        }
        quantity(request);
        switch (request.sourceType()) {
            case AUTHOR_PROFILE -> {
                if (request.authorUsername() == null || request.authorUsername().isBlank()
                        || request.novelId() != null || request.chapterId() != null) {
                    throw PearlGiftException.badRequest("invalid_source", "Author profile support requires only an author username.");
                }
            }
            case NOVEL -> {
                if (request.novelId() == null || request.novelId() < 1
                        || request.authorUsername() != null || request.chapterId() != null) {
                    throw PearlGiftException.badRequest("invalid_source", "Novel support requires only a novel ID.");
                }
            }
            case CHAPTER -> {
                if (request.chapterId() == null || request.chapterId() < 1
                        || (request.novelId() != null && request.novelId() < 1)
                        || request.authorUsername() != null) {
                    throw PearlGiftException.badRequest("invalid_source", "Chapter support requires a chapter ID and optional novel ID.");
                }
            }
        }
    }

    private long totalCost(long quantity) {
        try {
            return Math.multiplyExact(quantity, PEARL_PRICE_IN_SEASHELLS);
        } catch (ArithmeticException overflow) {
            throw PearlGiftException.badRequest("quantity_too_large", "The Pearl quantity is too large.");
        }
    }

    private long quantity(PearlGiftDtos.GiftRequest request) {
        BigDecimal value = request.pearlQuantity();
        if (value == null || value.signum() <= 0 || value.stripTrailingZeros().scale() > 0) {
            throw PearlGiftException.badRequest("invalid_quantity", "Pearl quantity must be a positive whole number.");
        }
        try {
            return value.longValueExact();
        } catch (ArithmeticException overflow) {
            throw PearlGiftException.badRequest("quantity_too_large", "The Pearl quantity is too large.");
        }
    }

    private void validateIdempotencyKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{1,80}")) {
            throw PearlGiftException.badRequest("invalid_idempotency_key", "A valid idempotency key is required.");
        }
    }

    private void rejectSelfGift(User sender, User author) {
        if (sender.getId().equals(author.getId())) {
            throw PearlGiftException.conflict("self_gifting_not_allowed", "You cannot support yourself.");
        }
    }

    private record ResolvedSource(User author, Long novelId, Long chapterId,
                                  PearlGiftDtos.GiftSource details) { }
}
