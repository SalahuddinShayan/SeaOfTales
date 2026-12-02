package com.seaoftales.wallet.service;

import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class WalletLedgerQueryService {
    private final WalletLedgerRepository ledger;

    public WalletLedgerQueryService(WalletLedgerRepository ledger) { this.ledger = ledger; }

    @Transactional(readOnly = true)
    public Optional<WalletLedgerEntry> findByKey(String key) { return ledger.findByIdempotencyKey(key); }

    @Transactional(readOnly = true)
    public Page<WalletLedgerEntry> page(Long walletId, int page, int size) {
        return ledger.findByWalletIdOrderByCreatedAtDescIdDesc(walletId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<WalletLedgerEntry> pageAll(int page, int size) {
        return ledger.findAll(PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
    }

    @Transactional(readOnly = true)
    public long ledgerNetTotal(Long walletId) { return ledger.sumAmountByWalletId(walletId); }

    @Transactional(readOnly = true)
    public long entryCount(Long walletId) { return ledger.countByWalletId(walletId); }
}
