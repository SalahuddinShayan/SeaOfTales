package com.seaoftales.content.entity;

import com.seaoftales.content.enums.PearlGiftSourceType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "pearl_gifts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_pearl_gift_sender_key", columnNames = {"sender_user_id", "idempotency_key"}),
                @UniqueConstraint(name = "uk_pearl_gift_ledger_entry", columnNames = "wallet_ledger_entry_id")
        },
        indexes = {
                @Index(name = "ix_pearl_gift_recipient_created", columnList = "recipient_author_user_id,created_at,id"),
                @Index(name = "ix_pearl_gift_novel_created", columnList = "novel_id,created_at,id"),
                @Index(name = "ix_pearl_gift_chapter_created", columnList = "chapter_id,created_at,id")
        },
        check = {
                @CheckConstraint(name = "ck_pearl_gift_positive_amount",
                        constraint = "pearl_quantity > 0 AND seashells_spent > 0"),
                @CheckConstraint(name = "ck_pearl_gift_not_self",
                        constraint = "sender_user_id <> recipient_author_user_id"),
                @CheckConstraint(name = "ck_pearl_gift_source",
                        constraint = "(source_type = 'AUTHOR_PROFILE' AND novel_id IS NULL AND chapter_id IS NULL) "
                                + "OR (source_type = 'NOVEL' AND novel_id IS NOT NULL AND chapter_id IS NULL) "
                                + "OR (source_type = 'CHAPTER' AND novel_id IS NOT NULL AND chapter_id IS NOT NULL)")
        })
public class PearlGift {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sender_user_id", nullable = false, updatable = false)
    private Long senderUserId;

    @Column(name = "recipient_author_user_id", nullable = false, updatable = false)
    private Long recipientAuthorUserId;

    @Column(name = "pearl_quantity", nullable = false, updatable = false)
    private long pearlQuantity;

    @Column(name = "seashells_spent", nullable = false, updatable = false)
    private long seashellsSpent;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20, updatable = false)
    private PearlGiftSourceType sourceType;

    @Column(name = "novel_id", updatable = false)
    private Long novelId;

    @Column(name = "chapter_id", updatable = false)
    private Long chapterId;

    @Column(name = "wallet_ledger_entry_id", nullable = false, updatable = false)
    private Long walletLedgerEntryId;

    @Column(name = "idempotency_key", nullable = false, length = 80, updatable = false)
    private String idempotencyKey;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PearlGift() { }

    public PearlGift(Long senderUserId, Long recipientAuthorUserId, long pearlQuantity,
                     long seashellsSpent, PearlGiftSourceType sourceType, Long novelId,
                     Long chapterId, Long walletLedgerEntryId, String idempotencyKey) {
        this.senderUserId = senderUserId;
        this.recipientAuthorUserId = recipientAuthorUserId;
        this.pearlQuantity = pearlQuantity;
        this.seashellsSpent = seashellsSpent;
        this.sourceType = sourceType;
        this.novelId = novelId;
        this.chapterId = chapterId;
        this.walletLedgerEntryId = walletLedgerEntryId;
        this.idempotencyKey = idempotencyKey;
    }

    public Long getId() { return id; }
    public Long getSenderUserId() { return senderUserId; }
    public Long getRecipientAuthorUserId() { return recipientAuthorUserId; }
    public long getPearlQuantity() { return pearlQuantity; }
    public long getSeashellsSpent() { return seashellsSpent; }
    public PearlGiftSourceType getSourceType() { return sourceType; }
    public Long getNovelId() { return novelId; }
    public Long getChapterId() { return chapterId; }
    public Long getWalletLedgerEntryId() { return walletLedgerEntryId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
