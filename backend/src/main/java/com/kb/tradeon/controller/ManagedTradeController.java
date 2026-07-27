package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ManagedTradeHistoryResponse;
import com.kb.tradeon.dto.ManagedTradeHistorySummaryResponse;
import com.kb.tradeon.dto.ManagedTradeRequest;
import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.dto.PortfolioRiskResponse;
import com.kb.tradeon.dto.TradeAlertResponse;
import com.kb.tradeon.dto.TradeDocumentChecklistItemResponse;
import com.kb.tradeon.dto.TradeDocumentChecklistUpdateRequest;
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

@Tag(name = "Managed Trades", description = "등록 거래 모니터링 API")
@RestController
@RequestMapping("/api/trades")
public class ManagedTradeController {

    private final ManagedTradeService managedTradeService;

    public ManagedTradeController(ManagedTradeService managedTradeService) {
        this.managedTradeService = managedTradeService;
    }

    @Operation(summary = "관리 거래 등록", description = "로그인 사용자의 환율 모니터링 거래를 등록합니다.")
    @PostMapping
    public ManagedTradeResponse create(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @Valid @RequestBody ManagedTradeRequest request
    ) {
        return managedTradeService.create(authorizationHeader, request);
    }

    @Operation(summary = "최근 관리 거래 목록", description = "로그인 사용자의 최근 거래 20건을 조회합니다.")
    @GetMapping
    public List<ManagedTradeResponse> findRecent(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        return managedTradeService.findRecent(authorizationHeader);
    }

    @Operation(summary = "관리 거래 수정", description = "목표환율, 주의환율, 손실한도, 알림 사용 여부 등 관리 거래 조건을 수정합니다.")
    @PutMapping("/{id}")
    public ManagedTradeResponse update(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody ManagedTradeRequest request
    ) {
        return managedTradeService.update(authorizationHeader, id, request);
    }

    @Operation(summary = "최근 관리 거래 상태 목록", description = "로그인 사용자의 거래별 현재 환율 기준 위험 상태를 조회합니다.")
    @GetMapping("/statuses")
    public List<ManagedTradeStatusResponse> findRecentStatuses(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        return managedTradeService.findRecentStatuses(authorizationHeader);
    }

    @Operation(summary = "포트폴리오 환리스크 요약", description = "등록 거래 전체를 통화별 수출입 순노출과 자연 헤지 효과 기준으로 집계합니다.")
    @GetMapping("/portfolio-risk")
    public PortfolioRiskResponse getPortfolioRisk(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        return managedTradeService.getPortfolioRisk(authorizationHeader);
    }

    @Operation(summary = "관리 거래 상태", description = "특정 거래의 현재 환율 기준 위험 상태와 오늘 할 일을 조회합니다.")
    @GetMapping("/{id}/status")
    public ManagedTradeStatusResponse getStatus(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.getStatus(authorizationHeader, id);
    }

    @Operation(summary = "관리 거래 손익 히스토리", description = "특정 거래의 최근 30일 상태/손익 스냅샷을 조회합니다.")
    @GetMapping("/{id}/history")
    public List<ManagedTradeHistoryResponse> getHistory(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @RequestParam(defaultValue = "30") int days
    ) {
        return managedTradeService.findHistory(authorizationHeader, id, days);
    }

    @Operation(summary = "관리 거래 손익 요약", description = "현재, 직전, 7일 전, 30일 전 예상 원화금액과 변화액을 조회합니다.")
    @GetMapping("/{id}/history/summary")
    public ManagedTradeHistorySummaryResponse getHistorySummary(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.getHistorySummary(authorizationHeader, id);
    }

    @Operation(summary = "오늘 할 일 조회", description = "거래별 오늘 할 일을 체크 상태와 함께 조회합니다.")
    @GetMapping("/{id}/today-actions")
    public List<TradeTodayActionResponse> getTodayActions(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        return managedTradeService.findTodayActions(authorizationHeader, id);
    }

    @Operation(summary = "오늘 할 일 체크 변경", description = "거래별 오늘 할 일의 완료 여부를 저장합니다.")
    @PutMapping("/{id}/today-actions/{actionId}")
    public TradeTodayActionResponse updateTodayAction(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @PathVariable Long actionId,
            @Valid @RequestBody TradeTodayActionUpdateRequest request
    ) {
        return managedTradeService.updateTodayAction(authorizationHeader, id, actionId, request);
    }

    @Operation(summary = "거래 알림 목록", description = "로그인 사용자의 최근 인앱 거래 알림을 조회합니다.")
    @GetMapping("/alerts")
    public List<TradeAlertResponse> findAlerts(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        return managedTradeService.findAlerts(authorizationHeader);
    }

    @Operation(summary = "거래 알림 읽음 처리", description = "인앱 거래 알림을 읽음 상태로 변경합니다.")
    @PostMapping("/alerts/{alertId}/read")
    public TradeAlertResponse markAlertRead(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long alertId
    ) {
        return managedTradeService.markAlertRead(authorizationHeader, alertId);
    }

    @Operation(summary = "거래 알림 읽지 않음 처리", description = "인앱 거래 알림을 읽지 않음 상태로 변경합니다.")
    @PostMapping("/alerts/{alertId}/unread")
    public TradeAlertResponse markAlertUnread(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long alertId
    ) {
        return managedTradeService.markAlertUnread(authorizationHeader, alertId);
    }

    @Operation(summary = "거래 알림 삭제", description = "인앱 거래 알림을 삭제합니다.")
    @DeleteMapping("/alerts/{alertId}")
    public void deleteAlert(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long alertId
    ) {
        managedTradeService.deleteAlert(authorizationHeader, alertId);
    }

    @Operation(summary = "거래별 상품 서류 체크리스트 조회", description = "특정 거래와 상품에 대해 사용자가 체크한 서류 준비 상태를 조회합니다.")
    @GetMapping("/{id}/document-checklist")
    public List<TradeDocumentChecklistItemResponse> getDocumentChecklist(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @RequestParam String productKey
    ) {
        return managedTradeService.findDocumentChecklist(authorizationHeader, id, productKey);
    }

    @Operation(summary = "거래별 상품 서류 체크리스트 저장", description = "특정 거래와 상품의 서류 준비 체크 상태를 저장합니다.")
    @PutMapping("/{id}/document-checklist")
    public TradeDocumentChecklistItemResponse updateDocumentChecklist(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody TradeDocumentChecklistUpdateRequest request
    ) {
        return managedTradeService.updateDocumentChecklist(authorizationHeader, id, request);
    }

    @Operation(summary = "관리 거래 상태 수동 갱신", description = "전체 관리 거래의 현재 상태를 갱신하고 히스토리/알림을 저장합니다.")
    @PostMapping("/refresh-statuses")
    public Map<String, Integer> refreshStatuses() {
        return Map.of("refreshedCount", managedTradeService.refreshAllTradeStatuses());
    }

    @Operation(summary = "관리 거래 삭제", description = "로그인 사용자의 등록 거래를 삭제합니다.")
    @DeleteMapping("/{id}")
    public void delete(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        managedTradeService.delete(authorizationHeader, id);
    }
}
