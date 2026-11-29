package com.shiftswap.mcp;

import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.service.ShiftService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShiftSwapMcpResourcesTest {

    private final ShiftService shiftService = mock(ShiftService.class);
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ShiftSwapMcpResources resources = new ShiftSwapMcpResources(shiftService, jsonMapper);

    @Test
    void upcomingWeekCoversSevenDaysFromTodayAndIncludesRange() {
        LocalDate today = LocalDate.now();
        ShiftResponse shift = new ShiftResponse(1L, 2L, "Jan",
                today.plusDays(1).atTime(10, 0), today.plusDays(1).atTime(16, 0));
        when(shiftService.getShifts(today, today.plusDays(6))).thenReturn(List.of(shift));

        JsonNode json = jsonMapper.readTree(resources.upcomingWeek());

        assertEquals(today.toString(), json.get("from").asString());
        assertEquals(today.plusDays(6).toString(), json.get("to").asString());
        assertEquals(1, json.get("shifts").size());
        assertEquals("Jan", json.get("shifts").get(0).get("employeeName").asString());
    }
}
