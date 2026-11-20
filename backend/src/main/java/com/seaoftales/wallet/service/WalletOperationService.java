package com.seaoftales.wallet.service;

import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.entity.WalletLedgerEntry;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class WalletOperationService {
    private final WalletMutationTransaction transaction;
    private final WalletLedgerQueryService ledger;
    private final WalletAccountRepository wallets;

    public WalletOperationService(WalletMutationTransaction transaction, WalletLedgerQueryService ledger,
                                  WalletAccountRepository wallets) {
        this.transaction = transaction;
        this.ledger = ledger;
        this.wallets = wallets;
    }

    public WalletDtos.OperationReceipt debit(Long userId, long amount, String idempotencyKey) {
        return apply(userId, userId, amount, idempotencyKey, WalletTransactionType.INTERNAL_DEBIT, null, null);
    }

    public WalletDtos.OperationReceipt chapterPurchaseDebit(Long userId, long amount, String idempotencyKey) {
        return apply(userId, userId, amount, idempotencyKey, WalletTransactionType.CHAPTER_PURCHASE_DEBIT, null, null);
    }

    public WalletDtos.OperationReceipt pearlGiftDebit(Long userId, long amount, String idempotencyKey) {
        return apply(userId, userId, amount, idempotencyKey, WalletTransactionType.PEARL_GIFT_DEBIT, null, null);
    }

    public WalletDtos.OperationReceipt chapterPriceDecreaseCredit(Long userId, long amount, String idempotencyKey) {
        return apply(userId, userId, amount, idempotencyKey, WalletTransactionType.CHAPTER_PRICE_DECREASE_CREDIT, null, null);
    }

    public WalletDtos.OperationReceipt administrativeCredit(Long userId, Long actorUserId, long amount,
                                                              String idempotencyKey, WalletCreditReason reason,
                                                              String note) {
        return apply(userId, actorUserId, amount, idempotencyKey,
                WalletTransactionType.ADMINISTRATIVE_CREDIT, reason, note);
    }

    private WalletDtos.OperationReceipt apply(Long userId, Long actorUserId, long amount,
                                              String idempotencyKey, WalletTransactionType type,
                                              WalletCreditReason reason, String note) {
        try {
            return transaction.apply(userId, actorUserId, amount, idempotencyKey, type, reason, note);
        } catch (DataIntegrityViolationException conflict) {
            WalletLedgerEntry previous = ledger.findByKey(idempotencyKey).orElse(null);
            if (previous == null) throw conflict;
            long requestedSignedAmount = type == WalletTransactionType.INTERNAL_DEBIT
                    || type == WalletTransactionType.CHAPTER_PURCHASE_DEBIT
                    || type == WalletTransactionType.PEARL_GIFT_DEBIT ? -amount : amount;
            Long requestedWalletId = wallets.findByUserIdAndCurrencyId(userId, CurrencyId.PLATFORM_CREDIT)
                    .map(wallet -> wallet.getId()).orElse(null);
            if (requestedWalletId == null || !previous.matches(requestedWalletId, userId, CurrencyId.PLATFORM_CREDIT,
                    requestedSignedAmount, type, actorUserId, reason, note)) throw WalletException.idempotencyConflict();
            return new WalletDtos.OperationReceipt(previous.getId(), previous.getAmount(),
                    previous.getBalanceAfter(), previous.getTransactionType(), previous.getCreatedAt());
        }
    }
}
