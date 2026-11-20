package com.seaoftales.content.entity;

import com.seaoftales.wallet.enums.CurrencyId;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name = "chapter_purchases", uniqueConstraints = {
        @UniqueConstraint(name = "uk_chapter_purchase_buyer_key", columnNames = {"buyer_user_id", "idempotency_key"}),
        @UniqueConstraint(name = "uk_chapter_purchase_ledger", columnNames = "wallet_ledger_entry_id")
}, indexes = @Index(name = "ix_chapter_purchase_chapter", columnList = "chapter_id,buyer_user_id"),
   check = @CheckConstraint(name="ck_chapter_purchase_positive_amount",constraint="amount_charged > 0"))
public class ChapterPurchase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "buyer_user_id", nullable = false, updatable = false) private Long buyerUserId;
    @Column(name = "chapter_id", nullable = false, updatable = false) private Long chapterId;
    @Column(name = "novel_id", nullable = false, updatable = false) private Long novelId;
    @Column(name = "chapter_number", nullable = false, length = 100, updatable = false) private String chapterNumber;
    @Column(name = "chapter_title", nullable = false, length = 255, updatable = false) private String chapterTitle;
    @Column(name = "edition_id", nullable = false, updatable = false) private Long editionId;
    @Column(name = "edition_version", nullable = false, updatable = false) private long editionVersion;
    @Column(name = "edition_updated_at", nullable = false, updatable = false) private Instant editionUpdatedAt;
    @Column(name = "content_hash", nullable = false, length = 64, updatable = false) private String contentHash;
    @Column(name = "amount_charged", nullable = false, updatable = false) private long amountCharged;
    @Enumerated(EnumType.STRING) @Column(name = "currency_id", nullable = false, length = 32, updatable = false) private CurrencyId currencyId;
    @Column(name = "wallet_ledger_entry_id", nullable = false, updatable = false) private Long walletLedgerEntryId;
    @Column(name = "idempotency_key", nullable = false, length = 120, updatable = false) private String idempotencyKey;
    @Column(nullable = false, length = 20, updatable = false) private String status;
    @CreationTimestamp @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    protected ChapterPurchase() { }
    public ChapterPurchase(Long buyerUserId, Long chapterId, Long novelId, String chapterNumber, String chapterTitle,
                           Long editionId, long editionVersion, Instant editionUpdatedAt, String contentHash, long amountCharged,
                           CurrencyId currencyId, Long walletLedgerEntryId, String idempotencyKey) {
        this.buyerUserId=buyerUserId; this.chapterId=chapterId; this.novelId=novelId; this.chapterNumber=chapterNumber;
        this.chapterTitle=chapterTitle; this.editionId=editionId; this.editionVersion=editionVersion; this.editionUpdatedAt=editionUpdatedAt;
        this.contentHash=contentHash; this.amountCharged=amountCharged; this.currencyId=currencyId;
        this.walletLedgerEntryId=walletLedgerEntryId; this.idempotencyKey=idempotencyKey; this.status="COMPLETED";
    }
    public Long getId(){return id;} public Long getBuyerUserId(){return buyerUserId;} public Long getChapterId(){return chapterId;}
    public Long getNovelId(){return novelId;} public String getChapterNumber(){return chapterNumber;} public String getChapterTitle(){return chapterTitle;}
    public Long getEditionId(){return editionId;} public Instant getEditionUpdatedAt(){return editionUpdatedAt;} public String getContentHash(){return contentHash;}
    public long getEditionVersion(){return editionVersion;}
    public long getAmountCharged(){return amountCharged;} public CurrencyId getCurrencyId(){return currencyId;}
    public Long getWalletLedgerEntryId(){return walletLedgerEntryId;} public String getIdempotencyKey(){return idempotencyKey;}
    public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
}
