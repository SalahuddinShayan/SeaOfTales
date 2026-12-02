package com.seaoftales.content.controller;

import com.seaoftales.content.service.AdminPurchaseHistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/purchases")
public class AdminPurchaseHistoryController {
    private final AdminPurchaseHistoryService history;

    public AdminPurchaseHistoryController(AdminPurchaseHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        try {
            return ResponseEntity.ok(history.list(page, size));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
        }
    }
}
