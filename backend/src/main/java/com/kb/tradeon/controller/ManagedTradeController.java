package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ManagedTradeHistoryResponse;
import com.kb.tradeon.dto.ManagedTradeHistorySummaryResponse;
import com.kb.tradeon.dto.ManagedTradeRequest;
import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.dto.PortfolioRiskResponse;
import com.kb.tradeon.dto.TradeAlertResponse;
import com.kb.tradeon.dto.TradeTodayActionResponse;
import com.kb.tradeon.dto.TradeTodayActionUpdateRequest;
import com.kb.tradeon.service.ManagedTradeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Managed Trades", description = "Trade risk monitoring API")
@RestController
@RequestMapping("/api/trades")
public class ManagedTradeController {

    private final ManagedTradeService managedTradeService;

    public ManagedTradeController(ManagedTradeService managedTradeService) {
        this.managedTradeService = managedTradeService;
    }

    @Operation(summary = "Create managed trade", description = "Registers a trade for the logged-in user.")
    @PostMapping
    public ManagedTradeResponse create(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @Valid @RequestBody ManagedTradeRequest request
    ) {
        return managedTradeService.create(authorizationHeader, request);
    }

    @Operation(summary = "List managed trades", description = "Returns the latest managed trades for the logged-in user.")
    @GetMapping
    public List<ManagedTradeResponse> findRecent(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        return managedTradeService.findRecent(authorizationHeader);
    }

    @Operation(summary = "Update managed trade", description = "Updates risk thresholds and application conditions for a trade.")
    @PutMapping("/{id}")
    public ManagedTradeResponse update(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody ManagedTradeRequest request
    ) {
        return managedTradeService.update(authorizationHeader, id, request);
    }

    @Operation(summary = "List managed trade statuses", description = "Returns current status for recent managed trades.")
    @GetMapping("/statuses")
    public List<ManagedTradeStatusResponse> findRecentStatuses(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        return managedTradeService.findRecentStatuses(authorizationHeader);
    }

    @Operation(summary = "Portfolio risk summary", description = "Aggregates net exposure and natural hedge effect by currency.")
    @GetMapping("/portfolio-risk")
    public PortfolioRiskResponse getPortfolioRisk(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        return managedTradeService.getPortfolioRisk(authorizationHeader);
    }

    @Operation(summary = "Get managed trade status", description = "Returns current risk status and actions for one trade.")
    @GetMapping("/{id}/status")
    public ManagedTradeStatusResponse getStatus(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.getStatus(authorizationHeader, id);
    }

    @Operation(summary = "Get profit/loss history", description = "Returns recent daily snapshots for one trade.")
    @GetMapping("/{id}/history")
    public List<ManagedTradeHistoryResponse> getHistory(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @RequestParam(defaultValue = "30") int days
    ) {
        return managedTradeService.findHistory(authorizationHeader, id, days);
    }

    @Operation(summary = "Get profit/loss summary", description = "Returns current, previous, weekly, and monthly KRW amount changes.")
    @GetMapping("/{id}/history/summary")
    public ManagedTradeHistorySummaryResponse getHistorySummary(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.getHistorySummary(authorizationHeader, id);
    }

    @Operation(summary = "Get trade actions", description = "Returns action items for one managed trade.")
    @GetMapping("/{id}/today-actions")
    public List<TradeTodayActionResponse> getTodayActions(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.findTodayActions(authorizationHeader, id);
    }

    @Operation(summary = "Update trade action", description = "Updates the completion state of an action item.")
    @PutMapping("/{id}/today-actions/{actionId}")
    public TradeTodayActionResponse updateTodayAction(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @PathVariable Long actionId,
            @Valid @RequestBody TradeTodayActionUpdateRequest request
    ) {
        return managedTradeService.updateTodayAction(authorizationHeader, id, actionId, request);
    }

    @Operation(summary = "List trade alerts", description = "Returns recent in-app alerts for the logged-in user.")
    @GetMapping("/alerts")
    public List<TradeAlertResponse> findAlerts(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        return managedTradeService.findAlerts(authorizationHeader);
    }

    @Operation(summary = "Mark alert read", description = "Marks an in-app alert as read.")
    @PostMapping("/alerts/{alertId}/read")
    public TradeAlertResponse markAlertRead(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long alertId
    ) {
        return managedTradeService.markAlertRead(authorizationHeader, alertId);
    }

    @Operation(summary = "Mark alert unread", description = "Marks an in-app alert as unread.")
    @PostMapping("/alerts/{alertId}/unread")
    public TradeAlertResponse markAlertUnread(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long alertId
    ) {
        return managedTradeService.markAlertUnread(authorizationHeader, alertId);
    }

    @Operation(summary = "Delete alert", description = "Deletes an in-app alert.")
    @DeleteMapping("/alerts/{alertId}")
    public void deleteAlert(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long alertId
    ) {
        managedTradeService.deleteAlert(authorizationHeader, alertId);
    }

    @Operation(summary = "Refresh managed trade statuses", description = "Admin-only endpoint to refresh all trade statuses.")
    @PostMapping("/refresh-statuses")
    public Map<String, Integer> refreshStatuses(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        return Map.of("refreshedCount", managedTradeService.refreshAllTradeStatusesForAdmin(authorizationHeader));
    }

    @Operation(summary = "Delete managed trade", description = "Deletes a managed trade for the logged-in user.")
    @DeleteMapping("/{id}")
    public void delete(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        managedTradeService.delete(authorizationHeader, id);
    }
}
