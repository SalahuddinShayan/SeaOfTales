package com.seaoftales.content.dto;

import com.seaoftales.content.enums.PearlGiftSourceType;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class PearlGiftDtos {
    private PearlGiftDtos() { }

    public record GiftRequest(PearlGiftSourceType sourceType,
                              @Positive BigDecimal pearlQuantity,
                              @Size(max = 50) String authorUsername,
                              @Positive Long novelId,
                              @Positive Long chapterId) { }

    public record GiftSource(PearlGiftSourceType sourceType, Long novelId, String novelTitle,
                             Long chapterId, String chapterNumber, String chapterTitle) { }

    public record GiftPreview(String authorUsername, GiftSource source, long pearlPrice,
                              long pearlQuantity, long totalSeashellCost, long walletBalance) { }

    public record GiftReceipt(Long giftId, String authorUsername, GiftSource source,
                              long pearlQuantity, long totalSeashellsSpent,
                              long walletBalance, Instant createdAt) { }

    public record Error(String code, String message) { }
}
