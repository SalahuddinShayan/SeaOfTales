package com.seaoftales.content.controller;

import com.seaoftales.content.service.ChapterPurchaseService;
import com.seaoftales.content.service.ChapterPurchaseHistoryService;
import com.seaoftales.content.dto.ChapterPurchaseHistoryDtos;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/chapters")
public class ChapterPurchaseController {
    private final ChapterPurchaseService purchases;
    private final ChapterPurchaseHistoryService history;
    public ChapterPurchaseController(ChapterPurchaseService purchases, ChapterPurchaseHistoryService history){this.purchases=purchases;this.history=history;}
    @GetMapping("/purchases/me")
    public ChapterPurchaseHistoryDtos.PurchasePage history(
            @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,
            Authentication auth) {
        return history.history(auth.getName(), page, size);
    }
    @PostMapping("/{chapterId}/purchase")
    public ResponseEntity<?> purchase(@PathVariable Long chapterId,@RequestHeader(value="Idempotency-Key",required=false) String key,Authentication auth){
        try { return ResponseEntity.ok(purchases.purchase(auth.getName(),chapterId,key)); }
        catch(ChapterPurchaseService.PurchaseException ex){ return ResponseEntity.status(ex.status()).body(Map.of("code",ex.code(),"message",ex.getMessage())); }
        catch(IllegalArgumentException ex){ return ResponseEntity.badRequest().body(Map.of("code","invalid_request","message",ex.getMessage())); }
        catch(com.seaoftales.wallet.service.WalletException ex){ return ResponseEntity.status(ex.getStatus()).body(Map.of("code",ex.getCode(),"message",ex.getMessage())); }
    }
}
