package com.seaoftales.wallet.controller;

import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/admin/wallet-credits/users")
public class AdminWalletCreditController {
    private final AdminWalletCreditService credits;

    public AdminWalletCreditController(AdminWalletCreditService credits) {
        this.credits = credits;
    }

    @GetMapping("/search")
    public List<WalletDtos.AdminUserOption> searchUsers(@RequestParam String query,
                                                         Authentication authentication) {
        return credits.searchUsers(query, authentication.getName());
    }

    @GetMapping("/{userId}")
    public WalletDtos.AdminWalletDetails details(@PathVariable Long userId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return credits.walletDetails(userId, page, size);
    }

    @PostMapping("/{userId}")
    public WalletDtos.OperationReceipt credit(@PathVariable Long userId,
                                               @Valid @RequestBody WalletDtos.AdministrativeCreditRequest request,
                                               Authentication authentication) {
        return credits.credit(userId, authentication.getName(), request);
    }
}
