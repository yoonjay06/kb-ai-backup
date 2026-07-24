package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ManagedTradeRequest;
import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.service.ManagedTradeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Managed Trades", description = "?? ?? ???? API")
@RestController
@RequestMapping("/api/trades")
public class ManagedTradeController {

    private final ManagedTradeService managedTradeService;

    public ManagedTradeController(ManagedTradeService managedTradeService) {
        this.managedTradeService = managedTradeService;
    }

    @Operation(summary = "?? ?? ??", description = "??? ???? ?? ???? ??? ?????.")
    @PostMapping
    public ManagedTradeResponse create(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @Valid @RequestBody ManagedTradeRequest request
    ) {
        return managedTradeService.create(authorizationHeader, request);
    }

    @Operation(summary = "?? ?? ?? ??", description = "??? ???? ?? ?? 20?? ?????.")
    @GetMapping
    public List<ManagedTradeResponse> findRecent(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        return managedTradeService.findRecent(authorizationHeader);
    }

    @Operation(summary = "?? ?? ?? ?? ??", description = "??? ???? ??? ?? ?? ?? ?? ??? ?????.")
    @GetMapping("/statuses")
    public List<ManagedTradeStatusResponse> findRecentStatuses(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        return managedTradeService.findRecentStatuses(authorizationHeader);
    }

    @Operation(summary = "?? ?? ??", description = "?? ??? ?? ?? ?? ?? ??? ?? ? ?? ?????.")
    @GetMapping("/{id}/status")
    public ManagedTradeStatusResponse getStatus(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.getStatus(authorizationHeader, id);
    }

    @Operation(summary = "?? ?? ??", description = "??? ???? ?? ??? ?????.")
    @DeleteMapping("/{id}")
    public void delete(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        managedTradeService.delete(authorizationHeader, id);
    }
}
