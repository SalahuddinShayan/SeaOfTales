package com.seaoftales.wallet.entity;

import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.enums.WalletCreditReason;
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
@Table(name = "wallet_ledger_entries",
        uniqueConstraints = @UniqueConstraint(name = "uk_wallet_ledger_idempotency", columnNames = "idempotency_key"),
        indexes = @Index(name = "ix_wallet_ledger_history", columnList = "wallet_id,created_at,id"),
        check = {
                @CheckConstraint(name = "ck_wallet_ledger_balance_nonnegative", constraint = "balance_after >= 0"),
                @CheckConstraint(name = "ck_wallet_ledger_amount_sign", constraint = "(transaction_type IN ('ADMINISTRATIVE_CREDIT', 'DEVELOPMENT_PROVISIONING_CREDIT', 'CHAPTER_PRICE_DECREASE_CREDIT') AND amount > 0) OR (transaction_type IN ('INTERNAL_DEBIT', 'CHAPTER_PURCHASE_DEBIT', 'PEARL_GIFT_DEBIT') AND amount < 0)")
        })
public class WalletLedgerEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wallet_id", nullable = false, updatable = false)
    private Long walletId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency_id", nullable = false, length = 32, updatable = false)
    private CurrencyId currencyId;

    @Column(name = "amount", nullable = false, updatable = false)
    private long amount;

    @Column(name = "balance_after", nullable = false, updatable = false)
    private long balanceAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 40, updatable = false)
    private WalletTransactionType transactionType;

    @Column(name = "idempotency_key", nullable = false, length = 120, updatable = false)
    private String idempotencyKey;

    @Column(name = "actor_user_id", updatable = false)
    private Long actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "credit_reason", length = 40, updatable = false)
    private WalletCreditReason creditReason;

    @Column(name = "credit_note", length = 500, updatable = false)
    private String creditNote;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WalletLedgerEntry() { }

    public WalletLedgerEntry(Long walletId, Long userId, CurrencyId currencyId, long amount, long balanceAfter,
                             WalletTransactionType transactionType, String idempotencyKey, Long actorUserId) {
        this(walletId, userId, currencyId, amount, balanceAfter, transactionType, idempotencyKey,
                actorUserId, null, null);
    }

    public WalletLedgerEntry(Long walletId, Long userId, CurrencyId currencyId, long amount, long balanceAfter,
                             WalletTransactionType transactionType, String idempotencyKey, Long actorUserId,
                             WalletCreditReason creditReason, String creditNote) {
        this.walletId = walletId;
        this.userId = userId;
        this.currencyId = currencyId;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.transactionType = transactionType;
        this.idempotencyKey = idempotencyKey;
        this.actorUserId = actorUserId;
        this.creditReason = creditReason;
        this.creditNote = creditNote;
    }

    public Long getId() { return id; }
    public Long getWalletId() { return walletId; }
    public Long getUserId() { return userId; }
    public CurrencyId getCurrencyId() { return currencyId; }
    public long getAmount() { return amount; }
    public long getBalanceAfter() { return balanceAfter; }
    public WalletTransactionType getTransactionType() { return transactionType; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getActorUserId() { return actorUserId; }
    public Instant getCreatedAt() { return createdAt; }
    public WalletCreditReason getCreditReason() { return creditReason; }
    public String getCreditNote() { return creditNote; }

    public boolean matches(Long requestedWalletId, Long requestedUserId, CurrencyId requestedCurrencyId,
                           long requestedAmount, WalletTransactionType requestedType, Long requestedActorId,
                           WalletCreditReason requestedReason, String requestedNote) {
        return walletId.equals(requestedWalletId) && userId.equals(requestedUserId)
                && currencyId == requestedCurrencyId && amount == requestedAmount
                && transactionType == requestedType
                && java.util.Objects.equals(actorUserId, requestedActorId)
                && creditReason == requestedReason
                && java.util.Objects.equals(creditNote, requestedNote);
    }
}
