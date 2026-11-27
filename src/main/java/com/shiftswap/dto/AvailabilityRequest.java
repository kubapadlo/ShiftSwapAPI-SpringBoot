package com.shiftswap.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AvailabilityRequest(
        @NotBlank @Size(max = 500) String text) {
}
