package com.seaoftales.wallet.enums;

public enum WalletTransactionType {
    ADMINISTRATIVE_CREDIT,
    /** Retained to read ledger rows created by the earlier development provisioning operation. */
    DEVELOPMENT_PROVISIONING_CREDIT,
    INTERNAL_DEBIT,
    CHAPTER_PURCHASE_DEBIT,
    CHAPTER_PRICE_DECREASE_CREDIT,
    PEARL_GIFT_DEBIT
}
