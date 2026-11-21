package com.shiftswap.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public record ShiftResponse(
        Long id,
        Long employeeId,
        String employeeName,
        LocalDateTime startsAt,
        LocalDateTime endsAt) implements Serializable {
}
