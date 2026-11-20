package com.seaoftales.wallet.repository;

import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.enums.CurrencyId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/** Deliberately omits account deletion operations. */
public interface WalletAccountRepository extends Repository<WalletAccount, Long> {
    WalletAccount saveAndFlush(WalletAccount wallet);

    Optional<WalletAccount> findById(Long id);

    Optional<WalletAccount> findByUserIdAndCurrencyId(Long userId, CurrencyId currencyId);

    long countByUserIdAndCurrencyId(Long userId, CurrencyId currencyId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE WalletAccount wallet SET wallet.balance = :newBalance, wallet.version = wallet.version + 1, "
            + "wallet.updatedAt = :updatedAt WHERE wallet.id = :walletId AND wallet.version = :version")
    int updateBalance(@Param("walletId") Long walletId, @Param("version") long version,
                      @Param("newBalance") long newBalance, @Param("updatedAt") Instant updatedAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT wallet FROM WalletAccount wallet WHERE wallet.userId = :userId AND wallet.currencyId = :currencyId")
    Optional<WalletAccount> findByUserAndCurrencyForUpdate(@Param("userId") Long userId,
                                                           @Param("currencyId") CurrencyId currencyId);
}
