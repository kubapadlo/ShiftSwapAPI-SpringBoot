package com.shiftswap.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ShiftRequest(
        @NotNull Long employeeId,
        @NotNull LocalDateTime startsAt,
        @NotNull LocalDateTime endsAt) {
}
