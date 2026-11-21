package com.shiftswap.controller;

import com.shiftswap.dto.ShiftRequest;
import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.service.ShiftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/shifts")
@Tag(name = "Shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping
    @Operation(summary = "Get the schedule between two dates")
    public List<ShiftResponse> getShifts(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return shiftService.getShifts(from, to);
    }

    @GetMapping("/my")
    @Operation(summary = "Get my upcoming shifts")
    public List<ShiftResponse> getMyShifts(Principal principal) {
        return shiftService.getMyShifts(principal.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Create a shift")
    public ShiftResponse createShift(@Valid @RequestBody ShiftRequest request) {
        return shiftService.createShift(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Update a shift")
    public ShiftResponse updateShift(@PathVariable Long id, @Valid @RequestBody ShiftRequest request) {
        return shiftService.updateShift(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Delete a shift")
    public void deleteShift(@PathVariable Long id) {
        shiftService.deleteShift(id);
    }
}
