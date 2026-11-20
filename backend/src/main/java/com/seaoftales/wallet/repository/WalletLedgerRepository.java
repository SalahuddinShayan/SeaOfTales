package com.seaoftales.wallet.repository;

import com.seaoftales.wallet.entity.WalletLedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Append-only repository surface: no update or delete methods are exposed. */
public interface WalletLedgerRepository extends Repository<WalletLedgerEntry, Long> {
    WalletLedgerEntry save(WalletLedgerEntry entry);

    WalletLedgerEntry saveAndFlush(WalletLedgerEntry entry);

    Optional<WalletLedgerEntry> findByIdempotencyKey(String idempotencyKey);

    Page<WalletLedgerEntry> findByWalletIdOrderByCreatedAtDescIdDesc(Long walletId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(entry.amount), 0) FROM WalletLedgerEntry entry WHERE entry.walletId = :walletId")
    long sumAmountByWalletId(@Param("walletId") Long walletId);

    @Query("SELECT COUNT(entry) FROM WalletLedgerEntry entry WHERE entry.walletId = :walletId")
    long countByWalletId(@Param("walletId") Long walletId);
}
