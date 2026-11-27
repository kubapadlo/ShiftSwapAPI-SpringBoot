package com.shiftswap.controller;

import com.shiftswap.dto.AvailabilityRequest;
import com.shiftswap.dto.AvailabilitySlot;
import com.shiftswap.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/availability")
@Tag(name = "Availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PostMapping
    @Operation(summary = "Describe my availability in plain text, the LLM turns it into time slots")
    public List<AvailabilitySlot> saveAvailability(@Valid @RequestBody AvailabilityRequest request, Principal principal) {
        return availabilityService.saveAvailability(principal.getName(), request.text());
    }

    @GetMapping("/my")
    @Operation(summary = "Get my availability")
    public List<AvailabilitySlot> getMyAvailability(Principal principal) {
        return availabilityService.getMyAvailability(principal.getName());
    }
}
