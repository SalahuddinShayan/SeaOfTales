package com.seaoftales.wallet.service;

import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public class WalletService {
    public static final int MAX_LEDGER_PAGE_SIZE = 50;

    private final UserRepository users;
    private final WalletMutationTransaction transaction;
    private final WalletLedgerQueryService ledger;
    private final WalletOperationService operations;

    public WalletService(UserRepository users, WalletMutationTransaction transaction,
                         WalletLedgerQueryService ledger, WalletOperationService operations) {
        this.users = users;
        this.transaction = transaction;
        this.ledger = ledger;
        this.operations = operations;
    }

    public WalletDtos.WalletView currentWallet(String username) {
        return walletView(transaction.getOrCreateForUsername(username));
    }

    public WalletDtos.LedgerPage currentLedger(String username, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_LEDGER_PAGE_SIZE) {
            throw WalletException.badRequest("Invalid ledger pagination.");
        }
        WalletAccount wallet = transaction.getOrCreateForUsername(username);
        Page<com.seaoftales.wallet.entity.WalletLedgerEntry> result = ledger.page(wallet.getId(), page, size);
        return new WalletDtos.LedgerPage(result.getContent().stream().map(entry ->
                new WalletDtos.LedgerItem(entry.getId(), entry.getAmount(), entry.getBalanceAfter(),
                        entry.getTransactionType(), entry.getCreditReason(), entry.getCreditNote(),
                        entry.getCreatedAt())).toList(),
                page, size, result.getTotalElements(), result.getTotalPages());
    }

    /** Service-level debit API for later purchase workflows; no client-facing mutation route is exposed. */
    public WalletDtos.OperationReceipt debit(Long userId, long amount, String idempotencyKey) {
        return operations.debit(userId, amount, idempotencyKey);
    }

    public Long userId(String username) {
        return users.findByUsername(username).map(user -> user.getId()).orElseThrow(WalletException::notFound);
    }

    private WalletDtos.WalletView walletView(WalletAccount wallet) {
        return new WalletDtos.WalletView(wallet.getCurrencyId(), wallet.getBalance(),
                wallet.getCreatedAt(), wallet.getUpdatedAt());
    }
}
