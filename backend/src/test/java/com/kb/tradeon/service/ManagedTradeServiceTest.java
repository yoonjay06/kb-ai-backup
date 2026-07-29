package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.ManagedTradeHistory;
import com.kb.tradeon.domain.TradeAlert;
import com.kb.tradeon.domain.TradeTodayActionItem;
import com.kb.tradeon.domain.UserRole;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.dto.PortfolioRiskResponse;
import com.kb.tradeon.repository.ManagedTradeHistoryRepository;
import com.kb.tradeon.repository.ManagedTradeRepository;
import com.kb.tradeon.repository.TradeAlertRepository;
import com.kb.tradeon.repository.TradeDocumentChecklistRepository;
import com.kb.tradeon.repository.TradeTodayActionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManagedTradeServiceTest {

    private static final String AUTH_HEADER = "Bearer test-token";

    private final ManagedTradeRepository managedTradeRepository = mock(ManagedTradeRepository.class);
    private final ManagedTradeHistoryRepository managedTradeHistoryRepository = mock(ManagedTradeHistoryRepository.class);
    private final TradeAlertRepository tradeAlertRepository = mock(TradeAlertRepository.class);
    private final TradeDocumentChecklistRepository tradeDocumentChecklistRepository = mock(TradeDocumentChecklistRepository.class);
    private final TradeTodayActionRepository tradeTodayActionRepository = mock(TradeTodayActionRepository.class);
    private final EcosClient ecosClient = mock(EcosClient.class);
    private final AuthService authService = mock(AuthService.class);
    private final AppUser user = new AppUser("testuser", "테스트 사용자", "hash", UserRole.USER);
    private final ManagedTradeService service = new ManagedTradeService(
            managedTradeRepository,
            managedTradeHistoryRepository,
            tradeAlertRepository,
            tradeDocumentChecklistRepository,
            tradeTodayActionRepository,
            ecosClient,
            authService,
            new RiskDecisionService()
    );

    @BeforeEach
    void setUp() {
        when(tradeTodayActionRepository.findByTradeAndActionDateAndActionText(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(tradeTodayActionRepository.save(any(TradeTodayActionItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void returnsRiskStatusAndCreatesHistoryAndAlertWhenEstimatedLossExceedsLimit() {
        ManagedTrade trade = managedTrade("export", "US", "USD", 100000L, LocalDate.now().plusMonths(2), 1480.0, 1450.0, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(trade));
        when(managedTradeRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(trade));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1440.0));
        when(managedTradeHistoryRepository.findByTradeAndSnapshotDate(eq(trade), any())).thenReturn(Optional.empty());
        when(tradeAlertRepository.save(any(TradeAlert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ManagedTradeStatusResponse response = service.getStatus(AUTH_HEADER, 1L);

        assertThat(response.status()).isEqualTo("risk");
        assertThat(response.estimatedLossKrw()).isEqualTo(4_000_000L);
        verify(managedTradeHistoryRepository).save(any(ManagedTradeHistory.class));
        verify(tradeAlertRepository).save(any(TradeAlert.class));
    }

    @Test
    void returnsCautionBeforeLossLimitIsFullyExceeded() {
        ManagedTrade trade = managedTrade("export", "US", "USD", 100000L, LocalDate.now().plusMonths(2), 1480.0, 1400.0, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(4L, user)).thenReturn(Optional.of(trade));
        when(managedTradeRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(trade));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1459.0));
        when(managedTradeHistoryRepository.findByTradeAndSnapshotDate(eq(trade), any())).thenReturn(Optional.empty());
        when(tradeAlertRepository.save(any(TradeAlert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ManagedTradeStatusResponse response = service.getStatus(AUTH_HEADER, 4L);

        assertThat(response.status()).isEqualTo("caution");
        assertThat(response.estimatedLossKrw()).isEqualTo(2_100_000L);
        verify(tradeAlertRepository).save(any(TradeAlert.class));
    }

    @Test
    void naturalHedgeReducesEstimatedLossForSameCurrencyOppositeTrades() {
        ManagedTrade usdExport = managedTrade("export", "US", "USD", 100000L, LocalDate.now().plusMonths(2), 1480.0, 1450.0, 3_000_000L);
        ManagedTrade usdImport = managedTrade("import", "US", "USD", 80000L, LocalDate.now().plusMonths(1), 1480.0, 1510.0, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(5L, user)).thenReturn(Optional.of(usdExport));
        when(managedTradeRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(usdExport, usdImport));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1440.0));
        when(managedTradeHistoryRepository.findByTradeAndSnapshotDate(eq(usdExport), any())).thenReturn(Optional.empty());
        when(tradeAlertRepository.save(any(TradeAlert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ManagedTradeStatusResponse response = service.getStatus(AUTH_HEADER, 5L);

        assertThat(response.status()).isEqualTo("caution");
        assertThat(response.estimatedLossKrw()).isEqualTo(800_000L);
    }

    @Test
    void returnsCautionStatusWhenSettlementDateIsClose() {
        ManagedTrade trade = managedTrade("import", "US", "USD", 100000L, LocalDate.now().plusDays(7), 1480.0, 1510.0, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(2L, user)).thenReturn(Optional.of(trade));
        when(managedTradeRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(trade));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1481.0));
        when(managedTradeHistoryRepository.findByTradeAndSnapshotDate(eq(trade), any())).thenReturn(Optional.empty());
        when(tradeAlertRepository.save(any(TradeAlert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ManagedTradeStatusResponse response = service.getStatus(AUTH_HEADER, 2L);

        assertThat(response.status()).isEqualTo("caution");
        verify(managedTradeHistoryRepository).save(any(ManagedTradeHistory.class));
        verify(tradeAlertRepository).save(any(TradeAlert.class));
    }

    @Test
    void usesTradeCurrencyRatesForManagedTradeStatus() {
        ManagedTrade trade = managedTrade("import", "JP", "JPY", 8_000_000L, LocalDate.now().plusMonths(2), 9.8, 10.1, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(3L, user)).thenReturn(Optional.of(trade));
        when(managedTradeRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(trade));
        when(ecosClient.fetchRecentDailyRates("JPY", 14)).thenReturn(List.of(9.8, 9.9));
        when(managedTradeHistoryRepository.findByTradeAndSnapshotDate(eq(trade), any())).thenReturn(Optional.empty());

        ManagedTradeStatusResponse response = service.getStatus(AUTH_HEADER, 3L);

        assertThat(response.currentRate()).isEqualTo(9.9);
        assertThat(response.expectedKrwAmount()).isEqualTo(79_200_000L);
        assertThat(response.changeFromPreviousKrw()).isEqualTo(800_000L);
    }

    @Test
    void refreshesAllTradesAndReusesRatesByCurrency() {
        ManagedTrade usdTrade = managedTrade("export", "US", "USD", 100000L, LocalDate.now().plusMonths(2), 1480.0, 1450.0, 3_000_000L);
        ManagedTrade jpyTrade = managedTrade("import", "JP", "JPY", 8_000_000L, LocalDate.now().plusMonths(2), 9.8, 10.1, 3_000_000L);
        when(managedTradeRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(usdTrade, jpyTrade));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1440.0));
        when(ecosClient.fetchRecentDailyRates("JPY", 14)).thenReturn(List.of(9.8, 9.9));
        when(managedTradeHistoryRepository.findByTradeAndSnapshotDate(any(), any())).thenReturn(Optional.empty());
        when(tradeAlertRepository.save(any(TradeAlert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        int refreshed = service.refreshAllTradeStatuses();

        assertThat(refreshed).isEqualTo(2);
        verify(managedTradeHistoryRepository, org.mockito.Mockito.times(2)).save(any(ManagedTradeHistory.class));
    }

    @Test
    void summarizesPortfolioNetExposureByCurrency() {
        ManagedTrade usdExport = managedTrade("export", "US", "USD", 100000L, LocalDate.now().plusMonths(2), 1480.0, 1450.0, 3_000_000L);
        ManagedTrade usdImport = managedTrade("import", "US", "USD", 40000L, LocalDate.now().plusMonths(1), 1480.0, 1510.0, 3_000_000L);
        ManagedTrade jpyImport = managedTrade("import", "JP", "JPY", 8_000_000L, LocalDate.now().plusMonths(2), 9.8, 10.1, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(usdExport, usdImport, jpyImport));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1500.0));
        when(ecosClient.fetchRecentDailyRates("JPY", 14)).thenReturn(List.of(9.8, 10.0));

        PortfolioRiskResponse response = service.getPortfolioRisk(AUTH_HEADER);

        assertThat(response.tradeCount()).isEqualTo(3);
        assertThat(response.currencyExposures()).hasSize(2);
        assertThat(response.totalGrossExposureKrw()).isEqualTo(290_000_000L);
        assertThat(response.totalNetExposureKrw()).isEqualTo(170_000_000L);
        assertThat(response.naturalHedgeReductionKrw()).isEqualTo(120_000_000L);
        assertThat(response.naturalHedgeReductionPct()).isEqualTo(41.38);
        assertThat(response.currencyExposures())
                .anySatisfy(exposure -> {
                    assertThat(exposure.currency()).isEqualTo("USD");
                    assertThat(exposure.netAmount()).isEqualTo(60000L);
                    assertThat(exposure.netDirection()).isEqualTo("export");
                });
    }

    @Test
    void deletesManagedTradeWhenExists() {
        ManagedTrade trade = managedTrade("export", "US", "USD", 100000L, LocalDate.now().plusMonths(2), 1480.0, 1450.0, 3_000_000L);
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(trade));

        service.delete(AUTH_HEADER, 1L);

        verify(managedTradeRepository).delete(trade);
        verify(tradeTodayActionRepository).deleteByTrade(trade);
    }

    @Test
    void throwsWhenDeletingMissingManagedTrade() {
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(managedTradeRepository.findByIdAndUser(99L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(AUTH_HEADER, 99L))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class);
        verify(managedTradeRepository, never()).delete(any());
    }

    private ManagedTrade managedTrade(String tradeType, String country, String currency, Long tradeAmount, LocalDate settlementDate, Double targetRate, Double warningRate, Long lossLimitKrw) {
        return new ManagedTrade(user, tradeType, country, currency, tradeAmount, settlementDate, targetRate, warningRate, lossLimitKrw);
    }
}
