package com.seaoftales.wallet.entity;

import com.seaoftales.wallet.enums.CurrencyId;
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
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "wallet_accounts",
        uniqueConstraints = @UniqueConstraint(name = "uk_wallet_user_currency", columnNames = {"user_id", "currency_id"}),
        indexes = @Index(name = "ix_wallet_user", columnList = "user_id"),
        check = @CheckConstraint(name = "ck_wallet_balance_nonnegative", constraint = "balance >= 0"))
public class WalletAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency_id", nullable = false, length = 32, updatable = false)
    private CurrencyId currencyId;

    @Column(name = "balance", nullable = false)
    private long balance;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WalletAccount() { }

    public WalletAccount(Long userId, CurrencyId currencyId) {
        this.userId = userId;
        this.currencyId = currencyId;
        this.balance = 0L;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public CurrencyId getCurrencyId() { return currencyId; }
    public long getBalance() { return balance; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
