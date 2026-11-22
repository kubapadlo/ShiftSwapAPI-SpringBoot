package com.shiftswap.dto;

import com.shiftswap.entity.OfferStatus;

import java.time.LocalDateTime;

public record OfferResponse(
        Long id,
        Long shiftId,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        String offeredByName,
        OfferStatus status,
        LocalDateTime createdAt) {
}
