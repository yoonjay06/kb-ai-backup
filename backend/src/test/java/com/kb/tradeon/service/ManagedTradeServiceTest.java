package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.repository.ManagedTradeRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManagedTradeServiceTest {

    private final ManagedTradeRepository managedTradeRepository = mock(ManagedTradeRepository.class);
    private final EcosClient ecosClient = mock(EcosClient.class);
    private final ManagedTradeService service = new ManagedTradeService(managedTradeRepository, ecosClient);

    @Test
    void returnsRiskStatusWhenEstimatedLossExceedsLimit() {
        ManagedTrade trade = new ManagedTrade(
                "export",
                "US",
                "USD",
                100000L,
                LocalDate.now().plusMonths(2),
                1480.0,
                1450.0,
                3_000_000L
        );
        when(managedTradeRepository.findById(1L)).thenReturn(Optional.of(trade));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1440.0));

        ManagedTradeStatusResponse response = service.getStatus(1L);

        assertThat(response.status()).isEqualTo("risk");
        assertThat(response.statusLabel()).isEqualTo("위험");
        assertThat(response.estimatedLossKrw()).isEqualTo(4_000_000L);
        assertThat(response.todayActions()).contains("선물환 견적을 우선 확인하세요.");
    }

    @Test
    void returnsCautionStatusWhenSettlementDateIsClose() {
        ManagedTrade trade = new ManagedTrade(
                "import",
                "US",
                "USD",
                100000L,
                LocalDate.now().plusDays(7),
                1480.0,
                1510.0,
                3_000_000L
        );
        when(managedTradeRepository.findById(2L)).thenReturn(Optional.of(trade));
        when(ecosClient.fetchRecentDailyRates("USD", 14)).thenReturn(List.of(1480.0, 1481.0));

        ManagedTradeStatusResponse response = service.getStatus(2L);

        assertThat(response.status()).isEqualTo("caution");
        assertThat(response.statusLabel()).isEqualTo("주의");
        assertThat(response.todayActions()).contains("입금/지급 예정일 기준 선물환 만기일을 확인하세요.");
    }

    @Test
    void usesTradeCurrencyRatesForManagedTradeStatus() {
        ManagedTrade trade = new ManagedTrade(
                "import",
                "JP",
                "JPY",
                8_000_000L,
                LocalDate.now().plusMonths(2),
                9.8,
                10.1,
                3_000_000L
        );
        when(managedTradeRepository.findById(3L)).thenReturn(Optional.of(trade));
        when(ecosClient.fetchRecentDailyRates("JPY", 14)).thenReturn(List.of(9.8, 9.9));

        ManagedTradeStatusResponse response = service.getStatus(3L);

        assertThat(response.currentRate()).isEqualTo(9.9);
        assertThat(response.expectedKrwAmount()).isEqualTo(79_200_000L);
        assertThat(response.changeFromPreviousKrw()).isEqualTo(800_000L);
    }

    @Test
    void deletesManagedTradeWhenExists() {
        when(managedTradeRepository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        verify(managedTradeRepository).deleteById(1L);
    }

    @Test
    void throwsWhenDeletingMissingManagedTrade() {
        when(managedTradeRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class);
    }
}
