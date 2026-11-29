package com.shiftswap.mcp;

import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.service.ShiftService;
import io.modelcontextprotocol.spec.McpSchema.GetPromptResult;
import io.modelcontextprotocol.spec.McpSchema.PromptMessage;
import io.modelcontextprotocol.spec.McpSchema.Role;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

@Component
public class ShiftSwapMcpResources {

    private final ShiftService shiftService;
    private final JsonMapper jsonMapper;

    public ShiftSwapMcpResources(ShiftService shiftService, JsonMapper jsonMapper) {
        this.shiftService = shiftService;
        this.jsonMapper = jsonMapper;
    }

    // ------mcp-resource------
    @McpResource(uri = "shiftswap://shifts/upcoming-week", name = "upcoming-week",
            description = "Schedule of the next 7 days, starting today", mimeType = "application/json")
    public String upcomingWeek() {
        LocalDate from = LocalDate.now();
        LocalDate to = from.plusDays(6);
        return jsonMapper.writeValueAsString(new Schedule(from, to, shiftService.getShifts(from, to)));
    }

    record Schedule(LocalDate from, LocalDate to, List<ShiftResponse> shifts) {
    }

    // ------mcp-prompt------
    @McpPrompt(name = "find-cover", description = "Helps to find a cover for a shift and put it on the exchange")
    public GetPromptResult findCover(@McpArg(name = "shiftId", description = "Id of the shift that needs a cover",
            required = true) String shiftId) {
        String text = "I need someone to cover my shift with id " + shiftId + ".\n"
                + "1. Call the findCoverCandidates tool with shiftId " + shiftId + " and tell me who could take it.\n"
                + "2. If I agree, call the offerShift tool with shiftId " + shiftId + ", so that a colleague can take it with the takeOffer tool.";
        PromptMessage message = new PromptMessage(Role.USER, new TextContent(text));
        return new GetPromptResult("Find a cover for shift " + shiftId, List.of(message));
    }
}
