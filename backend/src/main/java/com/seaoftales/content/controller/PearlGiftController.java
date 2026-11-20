package com.seaoftales.content.controller;

import com.seaoftales.content.dto.PearlGiftDtos;
import com.seaoftales.content.service.PearlGiftService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/author-gifts")
public class PearlGiftController {
    private final PearlGiftService gifts;

    public PearlGiftController(PearlGiftService gifts) {
        this.gifts = gifts;
    }

    @PostMapping("/preview")
    public PearlGiftDtos.GiftPreview preview(@Valid @RequestBody PearlGiftDtos.GiftRequest request,
                                             Authentication authentication) {
        return gifts.preview(authentication.getName(), request);
    }

    @PostMapping
    public PearlGiftDtos.GiftReceipt gift(
            @Valid @RequestBody PearlGiftDtos.GiftRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication) {
        return gifts.gift(authentication.getName(), request, idempotencyKey);
    }
}
