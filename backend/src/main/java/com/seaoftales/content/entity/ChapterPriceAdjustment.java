package com.seaoftales.content.entity;

import com.seaoftales.wallet.enums.CurrencyId;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name="chapter_price_adjustments", uniqueConstraints=@UniqueConstraint(name="uk_chapter_adjustment_entitlement_version",columnNames={"entitlement_id","edition_version"}),
       indexes=@Index(name="ix_chapter_adjustment_chapter",columnList="chapter_id,created_at,id"),
       check=@CheckConstraint(name="ck_chapter_adjustment_positive_credit",constraint="credited_amount > 0 AND previous_price > new_price"))
public class ChapterPriceAdjustment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="entitlement_id",nullable=false,updatable=false) private Long entitlementId;
    @Column(name="purchase_id",nullable=false,updatable=false) private Long purchaseId;
    @Column(name="chapter_id",nullable=false,updatable=false) private Long chapterId;
    @Column(name="previous_edition_id",nullable=false,updatable=false) private Long previousEditionId;
    @Column(name="edition_id",nullable=false,updatable=false) private Long editionId;
    @Column(name="previous_edition_version",nullable=false,updatable=false) private long previousEditionVersion;
    @Column(name="edition_version",nullable=false,updatable=false) private long editionVersion;
    @Column(name="previous_version",nullable=false,length=64,updatable=false) private String previousVersion;
    @Column(name="content_hash",nullable=false,length=64,updatable=false) private String contentHash;
    @Column(name="previous_price",nullable=false,updatable=false) private long previousPrice;
    @Column(name="new_price",nullable=false,updatable=false) private long newPrice;
    @Column(name="credited_amount",nullable=false,updatable=false) private long creditedAmount;
    @Enumerated(EnumType.STRING) @Column(name="currency_id",nullable=false,length=32,updatable=false) private CurrencyId currencyId;
    @Column(name="ledger_entry_id",nullable=false,updatable=false,unique=true) private Long ledgerEntryId;
    @Column(name="idempotency_key",nullable=false,length=120,updatable=false,unique=true) private String idempotencyKey;
    @CreationTimestamp @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected ChapterPriceAdjustment() { }
    public ChapterPriceAdjustment(Long entitlementId,Long purchaseId,Long chapterId,Long previousEditionId,Long editionId,long previousEditionVersion,long editionVersion,String previousVersion,String contentHash,
                                  long previousPrice,long newPrice,long creditedAmount,CurrencyId currencyId,Long ledgerEntryId,String idempotencyKey){
        this.entitlementId=entitlementId;this.purchaseId=purchaseId;this.chapterId=chapterId;this.previousEditionId=previousEditionId;
        this.editionId=editionId;this.previousEditionVersion=previousEditionVersion;this.editionVersion=editionVersion;this.previousVersion=previousVersion;this.contentHash=contentHash;this.previousPrice=previousPrice;this.newPrice=newPrice;this.creditedAmount=creditedAmount;
        this.currencyId=currencyId;this.ledgerEntryId=ledgerEntryId;this.idempotencyKey=idempotencyKey;
    }
    public Long getId(){return id;} public Long getEntitlementId(){return entitlementId;} public Long getChapterId(){return chapterId;}
    public Long getEditionId(){return editionId;} public long getCreditedAmount(){return creditedAmount;} public Instant getCreatedAt(){return createdAt;}
}
