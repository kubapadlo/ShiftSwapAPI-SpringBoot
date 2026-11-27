package com.shiftswap.service;

import com.shiftswap.dto.AvailabilitySlot;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.service.AvailabilityParser.ParsedAvailability;
import com.shiftswap.service.AvailabilityParser.ParsedDay;
import com.shiftswap.service.AvailabilityParser.ParsedSlot;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// ------unit-test------
class AvailabilityParserTest {

    private static final LocalTime OPENS_AT = LocalTime.of(8, 0);
    private static final LocalTime CLOSES_AT = LocalTime.of(22, 0);

    @Test
    void unmentionedDaysAreFullyAvailableAndMentionedDaysKeepOnlyTheirSlots() {
        ParsedAvailability parsed = new ParsedAvailability(List.of(
                new ParsedDay(DayOfWeek.TUESDAY, List.of(
                        new ParsedSlot(LocalTime.of(17, 0), LocalTime.of(22, 0)),
                        new ParsedSlot(LocalTime.of(8, 0), LocalTime.of(12, 0)))),
                new ParsedDay(DayOfWeek.SUNDAY, List.of())));

        List<AvailabilitySlot> slots = AvailabilityParser.toSlots(parsed, OPENS_AT, CLOSES_AT);

        assertEquals(List.of(
                new AvailabilitySlot(DayOfWeek.MONDAY, OPENS_AT, CLOSES_AT),
                new AvailabilitySlot(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                new AvailabilitySlot(DayOfWeek.TUESDAY, LocalTime.of(17, 0), LocalTime.of(22, 0)),
                new AvailabilitySlot(DayOfWeek.WEDNESDAY, OPENS_AT, CLOSES_AT),
                new AvailabilitySlot(DayOfWeek.THURSDAY, OPENS_AT, CLOSES_AT),
                new AvailabilitySlot(DayOfWeek.FRIDAY, OPENS_AT, CLOSES_AT),
                new AvailabilitySlot(DayOfWeek.SATURDAY, OPENS_AT, CLOSES_AT)), slots);
    }

    @Test
    void slotOutsideOpeningHoursIsRejected() {
        ParsedAvailability parsed = new ParsedAvailability(List.of(
                new ParsedDay(DayOfWeek.MONDAY, List.of(new ParsedSlot(LocalTime.of(6, 0), LocalTime.of(12, 0))))));

        assertThrows(BusinessException.class, () -> AvailabilityParser.toSlots(parsed, OPENS_AT, CLOSES_AT));
    }

    @Test
    void slotEndingBeforeItStartsIsRejected() {
        ParsedAvailability parsed = new ParsedAvailability(List.of(
                new ParsedDay(DayOfWeek.MONDAY, List.of(new ParsedSlot(LocalTime.of(15, 0), LocalTime.of(10, 0))))));

        assertThrows(BusinessException.class, () -> AvailabilityParser.toSlots(parsed, OPENS_AT, CLOSES_AT));
    }

    @Test
    void missingDaysListIsRejected() {
        assertThrows(BusinessException.class,
                () -> AvailabilityParser.toSlots(new ParsedAvailability(null), OPENS_AT, CLOSES_AT));
    }
}
