package com.seaoftales.content.service;

import com.seaoftales.content.dto.ChapterAccessResolution;
import com.seaoftales.content.dto.PublicChapterReaderResponse;
import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.*;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChapterAccessPolicy {
    private final ChapterRepository chapters;
    private final ChapterEditionRepository editions;
    private final ChapterEntitlementRepository entitlements;
    private final NovelRepository novels;
    private final WalletAccountRepository wallets;
    private final ChapterPriceReconciliationRepository reconciliations;
    private final ChapterPurchaseRepository purchases;
    public ChapterAccessPolicy(ChapterRepository chapters, ChapterEditionRepository editions,
                               ChapterEntitlementRepository entitlements, NovelRepository novels, WalletAccountRepository wallets,
                               ChapterPriceReconciliationRepository reconciliations, ChapterPurchaseRepository purchases) {
        this.chapters=chapters; this.editions=editions; this.entitlements=entitlements; this.novels=novels; this.wallets=wallets;this.reconciliations=reconciliations;
        this.purchases = purchases;
    }

    @Transactional(readOnly=true)
    public ChapterAccessResolution resolve(Long novelId, Long chapterId, Long userId, String username) {
        Chapter chapter=chapters.findById(chapterId).filter(row->row.getNovelId().equals(novelId)).orElse(null);
        Novel novel=chapter==null?null:novels.findById(novelId).orElse(null);
        ChapterEdition edition=chapter==null?null:editions.findByChapterId(chapterId).orElse(null);
        ChapterAccessState accessState = chapter == null ? null : accessStateFor(chapter.getState(), chapter.getAccessState());
        if(chapter==null||novel==null||accessState==null||!complete(edition))
            return new ChapterAccessResolution("NOT_FOUND",Map.of(),null,null,null);
        Map<String,Object> metadata=new LinkedHashMap<>();
        metadata.put("novelId",novel.getId()); metadata.put("novelTitle",novel.getTitle());
        metadata.put("chapterId",chapter.getId()); metadata.put("chapterNumber",chapter.getChapterNumber()); metadata.put("chapterTitle",edition.getTitle());
        if(chapter.isTemporarilyUnavailable()) {
            if(chapter.getUnavailabilityReason()!=null&&!chapter.getUnavailabilityReason().isBlank()) metadata.put("reason",chapter.getUnavailabilityReason());
            return new ChapterAccessResolution("TEMPORARILY_UNAVAILABLE",metadata,null,null,null);
        }
        long price;
        try { price=ChapterPricing.price(edition.getContent()); }
        catch (IllegalArgumentException | ArithmeticException invalid) { return new ChapterAccessResolution("NOT_FOUND",Map.of(),null,null,null); }
        boolean hasEntitlement = userId != null && entitlements.findByBuyerUserIdAndChapterId(userId, chapterId)
                .filter(entitlement -> purchases.findById(entitlement.getPurchaseId())
                        .filter(purchase -> purchase.getBuyerUserId().equals(userId)
                                && purchase.getChapterId().equals(chapterId)
                                && "COMPLETED".equals(purchase.getStatus()))
                        .isPresent())
                .isPresent();
        if(accessState==ChapterAccessState.EARLY_ACCESS_AD_WALL&&!hasEntitlement)
            return new ChapterAccessResolution("UNSUPPORTED_ACCESS_MODE",metadata,null,null,null);
        boolean released=accessState==ChapterAccessState.RELEASED;
        boolean paywall=accessState==ChapterAccessState.EARLY_ACCESS_PAYWALL;
        if(!released&&!hasEntitlement) {
            if(!paywall) return new ChapterAccessResolution("NOT_FOUND",Map.of(),null,null,null);
            if (reconciliations.existsByChapterIdAndStatus(chapterId, "FAILED"))
                return new ChapterAccessResolution("PRICE_RECONCILIATION_FAILED", metadata, price, null, null);
            if(reconciliations.existsByChapterIdAndStatus(chapterId,"PENDING"))
                return new ChapterAccessResolution("PRICE_RECONCILIATION_PENDING",metadata,price,null,null);
            Long balance=userId==null?null:wallets.findByUserIdAndCurrencyId(userId,CurrencyId.PLATFORM_CREDIT).map(w->w.getBalance()).orElse(0L);
            return new ChapterAccessResolution(username==null?"AUTHENTICATION_REQUIRED":"PURCHASE_REQUIRED",metadata,price,balance,null);
        }
        List<com.seaoftales.content.dto.PublicChapterReaderRow> rows=chapters.findPublicChapterReaderRowsByNovelId(novelId).stream()
                .filter(row -> {
                    try { ChapterPricing.characterCount(row.content()); return true; }
                    catch (IllegalArgumentException invalid) { return false; }
                }).toList();
        int index=-1;
        for(int i=0;i<rows.size();i++) if(rows.get(i).id().equals(chapterId)){index=i;break;}
        Long previous=index>0?rows.get(index-1).id():null;
        Long next=index>=0&&index<rows.size()-1?rows.get(index+1).id():null;
        PublicChapterReaderResponse reader=new PublicChapterReaderResponse(
                new PublicChapterReaderResponse.NovelDetails(novel.getId(),novel.getTitle()),
                new PublicChapterReaderResponse.ChapterDetails(chapterId,novelId,chapter.getChapterNumber(),edition.getTitle(),edition.getContent(),edition.getUpdatedAt()),
                new PublicChapterReaderResponse.Navigation(previous,next));
        return new ChapterAccessResolution("READABLE",metadata,null,null,reader);
    }

    @Transactional(readOnly=true)
    public boolean canReadChapter(Long chapterId, Long userId) {
        Chapter chapter=chapters.findById(chapterId).orElse(null);
        return chapter!=null && "READABLE".equals(resolve(chapter.getNovelId(),chapterId,userId,null).outcome());
    }

    private boolean complete(ChapterEdition edition) {
        if (edition == null || ChapterPricing.isWhitespaceOnly(edition.getTitle())) return false;
        try { ChapterPricing.characterCount(edition.getContent()); return true; }
        catch (IllegalArgumentException invalid) { return false; }
    }

    static ChapterAccessState accessStateFor(ChapterState state, ChapterAccessState accessState) {
        if (state == ChapterState.EDITED) return accessState;
        if (accessState != null) return null;
        return switch (state) {
            case EARLY_ACCESS_PAYWALL -> ChapterAccessState.EARLY_ACCESS_PAYWALL;
            case EARLY_ACCESS_AD_WALL -> ChapterAccessState.EARLY_ACCESS_AD_WALL;
            case RELEASED -> ChapterAccessState.RELEASED;
            default -> null;
        };
    }
}
