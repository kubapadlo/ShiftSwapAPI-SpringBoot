package com.shiftswap.controller;

import com.shiftswap.dto.OfferResponse;
import com.shiftswap.service.OfferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@Tag(name = "Offers")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @PostMapping("/api/shifts/{id}/offer")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Put my shift up for exchange")
    public OfferResponse createOffer(@PathVariable Long id, Principal principal) {
        return offerService.createOffer(id, principal.getName());
    }

    // ------pagination------
    @GetMapping("/api/offers")
    @Operation(summary = "Get open offers, newest first")
    public Page<OfferResponse> getOpenOffers(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return offerService.getOpenOffers(pageable);
    }

    @PostMapping("/api/offers/{id}/take")
    @Operation(summary = "Take an open offer")
    public OfferResponse takeOffer(@PathVariable Long id, Principal principal) {
        return offerService.takeOffer(id, principal.getName());
    }
}
