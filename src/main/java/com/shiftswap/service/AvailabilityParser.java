package com.shiftswap.service;

import com.shiftswap.dto.AvailabilitySlot;
import com.shiftswap.exception.AiUnavailableException;
import com.shiftswap.exception.BusinessException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;

@Component
public class AvailabilityParser {

    private static final String SYSTEM_PROMPT = """
            You convert an employee's description of their availability into time slots when they CAN work.
            The restaurant is open every day from %1$s to %2$s.
            Return only the days the description mentions. For a day the employee cannot work at all return an empty list of slots.
            "Morning" means %1$s-12:00, "afternoon" means 12:00-17:00, "evening" means 17:00-%2$s.
            Every slot must be within opening hours and "from" must be before "to".
            The description can be written in Polish or English.
            """;

    // --- structured output ---
    record ParsedSlot(LocalTime from, LocalTime to) {
    }

    record ParsedDay(DayOfWeek day, List<ParsedSlot> slots) {
    }

    record ParsedAvailability(List<ParsedDay> days) {
    }
    // -------------------------

    private final ChatClient chatClient;
    private final LocalTime opensAt;
    private final LocalTime closesAt;

    public AvailabilityParser(ChatClient.Builder chatClientBuilder,
                              @Value("${app.opening-hours.opens-at}") String opensAt,
                              @Value("${app.opening-hours.closes-at}") String closesAt) {
        this.opensAt = LocalTime.parse(opensAt);
        this.closesAt = LocalTime.parse(closesAt);
        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT.formatted(this.opensAt, this.closesAt))
                .build();
    }

    public List<AvailabilitySlot> parse(String text) {
        ParsedAvailability parsed;
        try {
            parsed = chatClient.prompt()
                    .user(text)
                    .call()
                    .entity(ParsedAvailability.class); // structured-output
        } catch (RuntimeException e) {
            throw new AiUnavailableException(e);
        }
        return toSlots(parsed, opensAt, closesAt);
    }

    // Walidacja reguł biznesowych (nie ufamy AI)
    static List<AvailabilitySlot> toSlots(ParsedAvailability parsed, LocalTime opensAt, LocalTime closesAt) {
        if (parsed == null || parsed.days() == null) {
            throw notUnderstood();
        }
        // przepakowuje listę dni od AI do wygodnego słownika; dict[day_of_week]=list[slots]
        Map<DayOfWeek, List<ParsedSlot>> slotsByDay = new EnumMap<>(DayOfWeek.class);
        for (ParsedDay day : parsed.days()) {
            if (day == null || day.day() == null) {
                throw notUnderstood();
            }
            List<ParsedSlot> daySlots = slotsByDay.computeIfAbsent(day.day(), d -> new ArrayList<>());
            if (day.slots() != null) {
                daySlots.addAll(day.slots());
            }
        }

        List<ParsedSlot> wholeDay = List.of(new ParsedSlot(opensAt, closesAt));
        List<AvailabilitySlot> result = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            List<ParsedSlot> daySlots = new ArrayList<>(slotsByDay.getOrDefault(day, wholeDay));
            for (ParsedSlot slot : daySlots) {
                requireValid(slot, opensAt, closesAt);
            }
            daySlots.sort(Comparator.comparing(ParsedSlot::from));
            for (ParsedSlot slot : daySlots) {
                result.add(new AvailabilitySlot(day, slot.from(), slot.to()));
            }
        }
        return result;
    }

    // walidacja godzin
    private static void requireValid(ParsedSlot slot, LocalTime opensAt, LocalTime closesAt) {
        if (slot == null || slot.from() == null || slot.to() == null) {
            throw notUnderstood();
        }
        if (!slot.from().isBefore(slot.to()) || slot.from().isBefore(opensAt) || slot.to().isAfter(closesAt)) {
            throw new BusinessException("Availability must be within opening hours " + opensAt + "-" + closesAt);
        }
    }

    private static BusinessException notUnderstood() {
        return new BusinessException("Could not understand the availability description, please rephrase it");
    }
}
