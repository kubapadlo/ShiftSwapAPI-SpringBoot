package com.shiftswap.mcp;

import com.shiftswap.dto.CoverCandidate;
import com.shiftswap.dto.OfferResponse;
import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.service.CoverCandidateService;
import com.shiftswap.service.OfferService;
import com.shiftswap.service.ShiftService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ShiftSwapMcpTools {

    private static final int OFFERS_PAGE_SIZE = 10;

    private final ShiftService shiftService;
    private final OfferService offerService;
    private final CoverCandidateService coverCandidateService;

    public ShiftSwapMcpTools(ShiftService shiftService, OfferService offerService,
                             CoverCandidateService coverCandidateService) {
        this.shiftService = shiftService;
        this.offerService = offerService;
        this.coverCandidateService = coverCandidateService;
    }

    // ------mcp-tool------
    @McpTool(name = "getMyShifts", description = "Returns the upcoming shifts of the logged-in employee")
    public List<ShiftResponse> getMyShifts() {
        return shiftService.getMyShifts(currentUserEmail());
    }

    @McpTool(name = "findCoverCandidates", description = "Returns colleagues who declared availability for the whole "
            + "shift and do not work at that time")
    public List<CoverCandidate> findCoverCandidates(@McpToolParam(description = "Id of my shift") Long shiftId) {
        return coverCandidateService.findCoverCandidates(shiftId, currentUserEmail());
    }

    @McpTool(name = "offerShift", description = "Puts a shift of the logged-in employee on the exchange")
    public OfferResponse offerShift(@McpToolParam(description = "Id of my shift") Long shiftId) {
        return offerService.createOffer(shiftId, currentUserEmail());
    }

    @McpTool(name = "getOpenOffers", description = "Returns open offers from the exchange, newest first, "
            + OFFERS_PAGE_SIZE + " per page; an empty list means there are no more pages")
    public List<OfferResponse> getOpenOffers(@McpToolParam(description = "Page number, starting from 0") int page) {
        PageRequest pageRequest = PageRequest.of(page, OFFERS_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "createdAt"));
        return offerService.getOpenOffers(pageRequest).getContent();
    }

    @McpTool(name = "takeOffer", description = "Takes an open shift offer from the exchange for the logged-in employee")
    public OfferResponse takeOffer(@McpToolParam(description = "Id of the offer to take") Long offerId) {
        return offerService.takeOffer(offerId, currentUserEmail());
    }

    private String currentUserEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
