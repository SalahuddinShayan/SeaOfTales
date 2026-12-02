package com.seaoftales.content.repository;

import com.seaoftales.content.entity.PearlGift;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PearlGiftRepository extends JpaRepository<PearlGift, Long> {
    List<PearlGift> findByWalletLedgerEntryIdIn(Collection<Long> walletLedgerEntryIds);

    Optional<PearlGift> findBySenderUserIdAndIdempotencyKey(Long senderUserId, String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT gift FROM PearlGift gift WHERE gift.senderUserId = :senderUserId "
            + "AND gift.idempotencyKey = :idempotencyKey")
    Optional<PearlGift> findBySenderAndKeyForUpdate(@Param("senderUserId") Long senderUserId,
                                                    @Param("idempotencyKey") String idempotencyKey);

    long countBySenderUserId(Long senderUserId);
}
