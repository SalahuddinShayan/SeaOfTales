package com.seaoftales.content.service;

import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.*;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.service.WalletException;
import com.seaoftales.wallet.service.WalletOperationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

@Service
public class ChapterPurchaseService {
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;
    private final NovelRepository novels;
    private final ChapterPurchaseRepository purchases;
    private final ChapterEntitlementRepository entitlements;
    private final UserRepository users;
    private final WalletOperationService wallet;
    private final ChapterPriceReconciliationRepository reconciliations;
    public ChapterPurchaseService(ChapterRepository chapters, ChapterEditionRepository editions, NovelRepository novels,
                                  ChapterPurchaseRepository purchases, ChapterEntitlementRepository entitlements,
                                  UserRepository users, WalletOperationService wallet,ChapterPriceReconciliationRepository reconciliations) {
        this.chapters=chapters;this.editions=editions;this.novels=novels;this.purchases=purchases;
        this.entitlements=entitlements;this.users=users;this.wallet=wallet;this.reconciliations=reconciliations;
    }

    @Transactional
    public PurchaseResult purchase(String username, Long chapterId, String idempotencyKey) {
        if(idempotencyKey==null||!idempotencyKey.matches("[A-Za-z0-9._:-]{1,80}"))
            throw new IllegalArgumentException("A valid idempotency key is required.");
        Chapter chapter=chapters.findByIdForUpdate(chapterId).orElseThrow(()->new PurchaseException(HttpStatus.NOT_FOUND,"chapter_not_found","Chapter not found."));
        User buyer=users.findByUsernameForUpdate(username).orElseThrow(WalletException::notFound);
        var prior=purchases.findByBuyerUserIdAndIdempotencyKey(buyer.getId(),idempotencyKey);
        if(prior.isPresent()) {
            ChapterPurchase purchase=prior.get();
            if(!purchase.getChapterId().equals(chapterId)) throw new PurchaseException(HttpStatus.CONFLICT,"idempotency_conflict","This request key was used for a different chapter.");
            return new PurchaseResult("ALREADY_PURCHASED",purchase.getId(),purchase.getAmountCharged(),purchase.getCurrencyId(),true);
        }
        var entitlement=entitlements.findByBuyerUserIdAndChapterId(buyer.getId(),chapterId);
        if(entitlement.isPresent()) {
            ChapterPurchase original=purchases.findById(entitlement.get().getPurchaseId())
                    .filter(row -> row.getBuyerUserId().equals(buyer.getId())
                            && row.getChapterId().equals(chapterId)
                            && "COMPLETED".equals(row.getStatus()))
                    .orElseThrow(() -> new PurchaseException(HttpStatus.CONFLICT, "invalid_entitlement",
                            "The chapter access record could not be validated."));
            return new PurchaseResult("ALREADY_PURCHASED",original.getId(),original.getAmountCharged(),CurrencyId.PLATFORM_CREDIT,true);
        }
        if(chapter.isTemporarilyUnavailable()) throw new PurchaseException(HttpStatus.CONFLICT,"temporarily_unavailable","This chapter is temporarily unavailable.");
        ChapterAccessState accessState = ChapterAccessPolicy.accessStateFor(chapter.getState(), chapter.getAccessState());
        if(accessState==null) throw new PurchaseException(HttpStatus.NOT_FOUND,"chapter_not_found","Chapter not found.");
        if(accessState==ChapterAccessState.RELEASED) throw new PurchaseException(HttpStatus.CONFLICT,"already_public","This chapter is publicly available and does not require purchase.");
        if(accessState!=ChapterAccessState.EARLY_ACCESS_PAYWALL) throw new PurchaseException(HttpStatus.CONFLICT,"unsupported_access_mode","This chapter cannot be purchased through this access mode.");
        if(reconciliations.existsUnresolvedByChapterId(chapterId)) throw new PurchaseException(HttpStatus.CONFLICT,"price_reconciliation_unresolved","Chapter pricing reconciliation must be resolved before purchase.");
        ChapterEdition edition=editions.findByChapterId(chapterId).orElseThrow(()->new PurchaseException(HttpStatus.CONFLICT,"edition_unavailable","Finalized chapter content is unavailable."));
        if(ChapterPricing.isWhitespaceOnly(edition.getTitle())||edition.getContent()==null||edition.getContent().isBlank())
            throw new PurchaseException(HttpStatus.CONFLICT,"edition_unavailable","Finalized chapter content is unavailable.");
        Novel novel=novels.findById(chapter.getNovelId()).orElseThrow(()->new PurchaseException(HttpStatus.NOT_FOUND,"chapter_not_found","Chapter not found."));
        final long price;
        try {
            price = ChapterPricing.price(edition.getContent());
        } catch (IllegalArgumentException | ArithmeticException invalidContent) {
            throw new PurchaseException(HttpStatus.CONFLICT, "edition_unavailable",
                    "Finalized chapter content is unavailable for purchase.");
        }
        String ledgerKey="chapter-purchase:"+buyer.getId()+":"+idempotencyKey;
        WalletDtos.OperationReceipt debit=wallet.chapterPurchaseDebit(buyer.getId(),price,ledgerKey);
        ChapterPurchase purchase=purchases.saveAndFlush(new ChapterPurchase(buyer.getId(),chapterId,novel.getId(),chapter.getChapterNumber(),edition.getTitle(),edition.getId(),edition.getContentVersion(),edition.getUpdatedAt(),sha256(edition.getContent()),price,CurrencyId.PLATFORM_CREDIT,debit.ledgerEntryId(),idempotencyKey));
        entitlements.saveAndFlush(new ChapterEntitlement(buyer.getId(),chapterId,purchase.getId(),price,edition.getId(),edition.getContentVersion(),sha256(edition.getContent())));
        return new PurchaseResult("PURCHASED",purchase.getId(),price,CurrencyId.PLATFORM_CREDIT,false);
    }

    private String sha256(String content) {
        return ChapterPricing.contentHash(content);
    }
    public record PurchaseResult(String outcome,Long purchaseId,long amount,CurrencyId currencyId,boolean existingEntitlement) { }
    public static class PurchaseException extends RuntimeException {
        private final HttpStatus status; private final String code;
        public PurchaseException(HttpStatus status,String code,String message){super(message);this.status=status;this.code=code;}
        public HttpStatus status(){return status;} public String code(){return code;}
    }
}
