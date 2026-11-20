package com.seaoftales.wallet.service;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.entity.WalletAccount;
import com.seaoftales.wallet.enums.CurrencyId;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletAccountRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminWalletCreditService {
    private static final int MAX_NOTE_LENGTH = 500;
    private static final int MAX_SEARCH_RESULTS = 20;
    private static final int MAX_LEDGER_PAGE_SIZE = 50;

    private final WalletService wallets;
    private final WalletOperationService operations;
    private final UserRepository users;
    private final WalletAccountRepository walletAccounts;
    private final WalletLedgerQueryService ledger;

    public AdminWalletCreditService(WalletService wallets, WalletOperationService operations,
                                    UserRepository users, WalletAccountRepository walletAccounts,
                                    WalletLedgerQueryService ledger) {
        this.wallets = wallets;
        this.operations = operations;
        this.users = users;
        this.walletAccounts = walletAccounts;
        this.ledger = ledger;
    }

    public List<WalletDtos.AdminUserOption> searchUsers(String query, String administratorUsername) {
        String normalized = query == null ? "" : query.strip();
        if (normalized.length() < 2 || normalized.length() > 100) {
            throw WalletException.badRequest("Search must be between 2 and 100 characters.");
        }
        Long administratorId = wallets.userId(administratorUsername);
        return users.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        normalized, normalized, PageRequest.of(0, MAX_SEARCH_RESULTS))
                .stream()
                .filter(user -> !user.getId().equals(administratorId))
                .map(this::toAdminUserOption)
                .toList();
    }

    public WalletDtos.AdminWalletDetails walletDetails(Long userId, int page, int size) {
        if (userId == null || userId < 1) throw WalletException.badRequest("A valid user is required.");
        if (page < 0 || size < 1 || size > MAX_LEDGER_PAGE_SIZE) {
            throw WalletException.badRequest("Invalid ledger pagination.");
        }
        User user = users.findById(userId).orElseThrow(WalletException::notFound);
        WalletAccount wallet = walletAccounts.findByUserIdAndCurrencyId(userId, CurrencyId.PLATFORM_CREDIT)
                .orElse(null);
        if (wallet == null) {
            return new WalletDtos.AdminWalletDetails(user.getId(), user.getUsername(), user.getEmail(),
                    user.getRole(), CurrencyId.PLATFORM_CREDIT, 0, List.of(), page, size, 0, 0);
        }
        var entries = ledger.page(wallet.getId(), page, size);
        var items = entries.getContent().stream().map(entry -> new WalletDtos.AdminLedgerItem(
                entry.getId(), entry.getAmount(), entry.getBalanceAfter(), entry.getTransactionType(),
                entry.getCreditReason(), entry.getCreditNote(), entry.getCreatedAt())).toList();
        return new WalletDtos.AdminWalletDetails(user.getId(), user.getUsername(), user.getEmail(),
                user.getRole(), wallet.getCurrencyId(), wallet.getBalance(), items, page, size,
                entries.getTotalElements(), entries.getTotalPages());
    }

    // This is an administrative adjustment, never a payment. Future customer credits must follow verified provider events.
    public WalletDtos.OperationReceipt credit(Long targetUserId, String administratorUsername,
                                                WalletDtos.AdministrativeCreditRequest request) {
        if (targetUserId == null || targetUserId < 1) {
            throw WalletException.badRequest("A valid target user is required.");
        }
        if (request.amount() <= 0) throw WalletException.badRequest("Amount must be a positive integer.");
        if (request.reason() == null) throw WalletException.badRequest("A credit reason is required.");
        String note = normalizeNote(request.note());
        if (request.reason() == WalletCreditReason.OTHER && (note == null || note.length() < 10)) {
            throw WalletException.badRequest("Provide a meaningful note of at least 10 characters for OTHER.");
        }
        Long actorId = wallets.userId(administratorUsername);
        if (targetUserId.equals(actorId)) {
            throw WalletException.badRequest("Administrators cannot credit their own wallet.");
        }
        return operations.administrativeCredit(targetUserId, actorId, request.amount(),
                request.idempotencyKey(), request.reason(), note);
    }

    private WalletDtos.AdminUserOption toAdminUserOption(User user) {
        return new WalletDtos.AdminUserOption(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }

    private String normalizeNote(String note) {
        if (note == null || note.isBlank()) return null;
        String normalized = note.strip();
        if (normalized.length() > MAX_NOTE_LENGTH) {
            throw WalletException.badRequest("The credit note cannot exceed 500 characters.");
        }
        return normalized;
    }
}
