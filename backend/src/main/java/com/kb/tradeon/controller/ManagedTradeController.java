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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Managed Trades", description = "등록 거래 모니터링 API")
@RestController
@RequestMapping("/api/trades")
public class ManagedTradeController {

    private final ManagedTradeService managedTradeService;

    public ManagedTradeController(ManagedTradeService managedTradeService) {
        this.managedTradeService = managedTradeService;
    }

    @Operation(summary = "관리 거래 등록", description = "환율 모니터링할 수출입 거래를 등록합니다.")
    @PostMapping
    public ManagedTradeResponse create(@Valid @RequestBody ManagedTradeRequest request) {
        return managedTradeService.create(request);
    }

    @Operation(summary = "최근 관리 거래 목록", description = "최근 등록된 거래 20건을 조회합니다.")
    @GetMapping
    public List<ManagedTradeResponse> findRecent() {
        return managedTradeService.findRecent();
    }

    @Operation(summary = "최근 관리 거래 상태 목록", description = "최근 등록된 거래의 현재 환율 기준 위험 상태를 조회합니다.")
    @GetMapping("/statuses")
    public List<ManagedTradeStatusResponse> findRecentStatuses() {
        return managedTradeService.findRecentStatuses();
    }

    @Operation(summary = "관리 거래 상태", description = "특정 거래의 현재 환율 기준 위험 상태와 오늘 할 일을 조회합니다.")
    @GetMapping("/{id}/status")
    public ManagedTradeStatusResponse getStatus(@PathVariable Long id) {
        return managedTradeService.getStatus(id);
    }

    @Operation(summary = "관리 거래 삭제", description = "등록된 관리 거래를 삭제합니다.")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        managedTradeService.delete(id);
    }
}
