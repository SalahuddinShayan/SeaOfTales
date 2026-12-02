package com.seaoftales.content.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name="chapter_entitlements", uniqueConstraints=@UniqueConstraint(name="uk_chapter_entitlement_user_chapter", columnNames={"buyer_user_id","chapter_id"}),
       indexes=@Index(name="ix_chapter_entitlement_chapter", columnList="chapter_id,buyer_user_id"),
       check=@CheckConstraint(name="ck_chapter_entitlement_reconciled_prices",constraint="original_price > 0 AND cumulative_price_credits >= 0 AND reconciled_price > 0"))
public class ChapterEntitlement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="buyer_user_id",nullable=false,updatable=false) private Long buyerUserId;
    @Column(name="chapter_id",nullable=false,updatable=false) private Long chapterId;
    @Column(name="purchase_id",nullable=false,updatable=false,unique=true) private Long purchaseId;
    @Column(name="original_price",nullable=false,updatable=false) private long originalPrice;
    @Column(name="cumulative_price_credits",nullable=false) private long cumulativePriceCredits;
    @Column(name="reconciled_price",nullable=false) private long reconciledPrice;
    @Column(name="reconciled_version",nullable=false,length=64) private String reconciledVersion;
    @Column(name="reconciled_edition_id",nullable=false) private Long reconciledEditionId;
    @Column(name="reconciled_edition_version",nullable=false) private long reconciledEditionVersion;
    @Version private long version;
    @CreationTimestamp @Column(name="granted_at",nullable=false,updatable=false) private Instant grantedAt;
    protected ChapterEntitlement() { }
    public ChapterEntitlement(Long buyerUserId, Long chapterId, Long purchaseId, long price, Long editionId, long editionVersion, String contentHash) {
        this.buyerUserId=buyerUserId;this.chapterId=chapterId;this.purchaseId=purchaseId;this.originalPrice=price;
        this.reconciledPrice=price;this.reconciledVersion=contentHash;this.reconciledEditionId=editionId;this.reconciledEditionVersion=editionVersion;
    }
    public Long getId(){return id;} public Long getBuyerUserId(){return buyerUserId;} public Long getChapterId(){return chapterId;}
    public Long getPurchaseId(){return purchaseId;} public long getOriginalPrice(){return originalPrice;}
    public long getCumulativePriceCredits(){return cumulativePriceCredits;} public long getReconciledPrice(){return reconciledPrice;}
    public String getReconciledVersion(){return reconciledVersion;} public Long getReconciledEditionId(){return reconciledEditionId;} public long getVersion(){return version;}
    public long getReconciledEditionVersion(){return reconciledEditionVersion;}
    public Instant getGrantedAt(){return grantedAt;}
    public void reconcile(long price, Long editionId, long editionVersion, String contentHash, long credit){this.reconciledPrice=price;this.reconciledEditionId=editionId;this.reconciledEditionVersion=editionVersion;this.reconciledVersion=contentHash;this.cumulativePriceCredits=Math.addExact(cumulativePriceCredits,credit);}
}
