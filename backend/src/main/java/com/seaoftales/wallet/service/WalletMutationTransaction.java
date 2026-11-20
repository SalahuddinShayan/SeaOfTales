package com.seaoftales.wallet.service;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class WalletMutationTransaction {
    private final UserRepository users;
    private final WalletAccountRepository wallets;
    private final WalletLedgerRepository ledger;
    private final EntityManager entityManager;

    WalletMutationTransaction(UserRepository users, WalletAccountRepository wallets,
                              WalletLedgerRepository ledger, EntityManager entityManager) {
        this.users = users;
        this.wallets = wallets;
        this.ledger = ledger;
        this.entityManager = entityManager;
    }

    @Transactional
    WalletAccount getOrCreateForUsername(String username) {
        User user = users.findByUsernameForUpdate(username).orElseThrow(WalletException::notFound);
        return getOrCreateLocked(user.getId());
    }

    @Transactional
    WalletDtos.OperationReceipt apply(Long userId, Long actorUserId, long positiveAmount,
                                      String idempotencyKey, WalletTransactionType type,
                                      WalletCreditReason creditReason, String creditNote) {
        if (positiveAmount <= 0) throw WalletException.badRequest("Amount must be a positive integer.");
        if (idempotencyKey == null || !idempotencyKey.matches("[A-Za-z0-9._:-]{1,120}")) {
            throw WalletException.badRequest("A valid idempotency key is required.");
        }
        if (userId == null || actorUserId == null || type == null) {
            throw WalletException.badRequest("The wallet operation is incomplete.");
        }
        validateCreditAudit(type, creditReason, creditNote);

        User user = users.findByIdForUpdate(userId).orElseThrow(WalletException::notFound);
        if (!users.existsById(actorUserId)) throw WalletException.notFound();
        WalletAccount wallet = getOrCreateLocked(user.getId());
        long signedAmount = isDebit(type)
                ? -positiveAmount : positiveAmount;

        var prior = ledger.findByIdempotencyKey(idempotencyKey);
        if (prior.isPresent()) {
            WalletLedgerEntry entry = prior.get();
            if (!entry.matches(wallet.getId(), userId, CurrencyId.PLATFORM_CREDIT,
                    signedAmount, type, actorUserId, creditReason, creditNote)) throw WalletException.idempotencyConflict();
            return receipt(entry);
        }

        final long newBalance;
        try {
            newBalance = Math.addExact(wallet.getBalance(), signedAmount);
        } catch (ArithmeticException overflow) {
            throw WalletException.badRequest("The resulting balance is outside the supported range.");
        }
        if (newBalance < 0) throw WalletException.insufficientFunds();

        int updated = wallets.updateBalance(wallet.getId(), wallet.getVersion(), newBalance, java.time.Instant.now());
        if (updated != 1) {
            throw new WalletException(org.springframework.http.HttpStatus.CONFLICT,
                    "wallet_update_conflict", "The wallet changed before this operation could be applied.");
        }
        entityManager.refresh(wallet);
        WalletLedgerEntry entry = ledger.save(new WalletLedgerEntry(wallet.getId(), userId,
                CurrencyId.PLATFORM_CREDIT, signedAmount, newBalance, type, idempotencyKey, actorUserId,
                creditReason, creditNote));
        entityManager.flush();
        return receipt(entry);
    }

    private WalletAccount getOrCreateLocked(Long userId) {
        return wallets.findByUserAndCurrencyForUpdate(userId, CurrencyId.PLATFORM_CREDIT)
                .orElseGet(() -> wallets.saveAndFlush(new WalletAccount(userId, CurrencyId.PLATFORM_CREDIT)));
    }

    private void validateCreditAudit(WalletTransactionType type, WalletCreditReason reason, String note) {
        if (type == WalletTransactionType.ADMINISTRATIVE_CREDIT) {
            if (reason == null) throw WalletException.badRequest("A credit reason is required.");
            if (note != null && note.length() > 500) {
                throw WalletException.badRequest("The credit note cannot exceed 500 characters.");
            }
            if (reason == WalletCreditReason.OTHER && (note == null || note.length() < 10)) {
                throw WalletException.badRequest("Provide a meaningful note of at least 10 characters for OTHER.");
            }
        } else if (reason != null || note != null) {
            throw WalletException.badRequest("Credit reasons are only valid for administrative credits.");
        }
    }

    private boolean isDebit(WalletTransactionType type) {
        return type == WalletTransactionType.INTERNAL_DEBIT
                || type == WalletTransactionType.CHAPTER_PURCHASE_DEBIT
                || type == WalletTransactionType.PEARL_GIFT_DEBIT;
    }

    private WalletDtos.OperationReceipt receipt(WalletLedgerEntry entry) {
        return new WalletDtos.OperationReceipt(entry.getId(), entry.getAmount(), entry.getBalanceAfter(),
                entry.getTransactionType(), entry.getCreatedAt());
    }
}
