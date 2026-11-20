package com.seaoftales.wallet.dto;

import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletTransactionType;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.identity.enums.UserRole;

import java.time.Instant;
import java.util.List;

public final class WalletDtos {
    private WalletDtos() { }

    public record WalletView(CurrencyId currencyId, long balance, Instant createdAt, Instant updatedAt) { }
    public record LedgerItem(Long id, long amount, long balanceAfter,
                             WalletTransactionType transactionType, WalletCreditReason creditReason,
                             String creditNote, Instant createdAt) { }
    public record LedgerPage(List<LedgerItem> content, int page, int size, long totalElements, int totalPages) { }
    public record OperationReceipt(Long ledgerEntryId, long amount, long resultingBalance,
                                   WalletTransactionType transactionType, Instant createdAt) { }
    public record AdminUserOption(Long id, String username, String email, UserRole role) { }
    public record AdminLedgerItem(Long id, long amount, long balanceAfter,
                                  WalletTransactionType transactionType, WalletCreditReason creditReason,
                                  String creditNote, Instant createdAt) { }
    public record AdminWalletDetails(Long userId, String username, String email, UserRole role,
                                     CurrencyId currencyId, long balance, List<AdminLedgerItem> ledger,
                                     int page, int size, long totalElements, int totalPages) { }
    public record AdministrativeCreditRequest(
                                   @jakarta.validation.constraints.Positive long amount,
                                   @jakarta.validation.constraints.NotBlank
                                   @jakarta.validation.constraints.Size(max = 120)
                                   @jakarta.validation.constraints.Pattern(regexp = "[A-Za-z0-9._:-]{1,120}")
                                   String idempotencyKey,
                                   @jakarta.validation.constraints.NotNull WalletCreditReason reason,
                                   @jakarta.validation.constraints.Size(max = 500) String note) { }
    public record Error(String code, String message) { }
}
