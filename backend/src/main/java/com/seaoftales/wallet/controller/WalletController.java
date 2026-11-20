package com.seaoftales.wallet.controller;

import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.service.WalletService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {
    private final WalletService wallets;

    public WalletController(WalletService wallets) { this.wallets = wallets; }

    @GetMapping
    public WalletDtos.WalletView current(Authentication authentication) {
        return wallets.currentWallet(authentication.getName());
    }

    @GetMapping("/ledger")
    public WalletDtos.LedgerPage ledger(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        Authentication authentication) {
        return wallets.currentLedger(authentication.getName(), page, size);
    }
}
