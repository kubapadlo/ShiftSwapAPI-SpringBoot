package com.shiftswap.dto;

import com.shiftswap.entity.ReportStatus;

import java.time.LocalDateTime;

public record ReportResponse(
        Long id,
        String month,
        ReportStatus status,
        String downloadUrl,
        LocalDateTime createdAt) {
}
