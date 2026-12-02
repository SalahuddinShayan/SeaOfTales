package com.seaoftales.identity.controller;

import com.seaoftales.identity.dto.AdminInvitationHistoryDtos;
import com.seaoftales.identity.service.AdminInvitationHistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/invitations")
public class AdminInvitationHistoryController {
    private final AdminInvitationHistoryService history;

    public AdminInvitationHistoryController(AdminInvitationHistoryService history) {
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
