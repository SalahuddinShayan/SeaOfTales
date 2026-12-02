package com.seaoftales.wallet.controller;

import com.seaoftales.wallet.service.AdminWalletActivityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/wallet-activity")
public class AdminWalletActivityController {
    private final AdminWalletActivityService activity;

    public AdminWalletActivityController(AdminWalletActivityService activity) {
        this.activity = activity;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        try {
            return ResponseEntity.ok(activity.list(page, size));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }
}
