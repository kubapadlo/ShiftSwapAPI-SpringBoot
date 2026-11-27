package com.shiftswap.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record AvailabilitySlot(DayOfWeek dayOfWeek, LocalTime from, LocalTime to) {
}
