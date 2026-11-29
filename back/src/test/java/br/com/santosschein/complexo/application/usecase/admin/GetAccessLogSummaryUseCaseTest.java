package br.com.santosschein.complexo.application.usecase.admin;

import br.com.santosschein.complexo.domain.model.SessionSearchCriteria;
import br.com.santosschein.complexo.domain.model.SessionStatusCounts;
import br.com.santosschein.complexo.domain.repository.UserSessionRepository;
import br.com.santosschein.complexo.interfaces.dto.response.AccessLogSummaryResponse;
import br.com.santosschein.complexo.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetAccessLogSummaryUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-10-23T22:40:00Z");
    private static final LocalDateTime NOW_UTC = LocalDateTime.of(2026, 10, 23, 22, 40);

    @Mock
    private UserSessionRepository userSessionRepository;

    private GetAccessLogSummaryUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetAccessLogSummaryUseCase(userSessionRepository, Clock.fixed(NOW, ZoneId.of("UTC")));
    }

    @Test
    void returnsTotalsByStatusForThePeriod() {
        when(userSessionRepository.countByStatus(any())).thenReturn(new SessionStatusCounts(6, 2, 3, 1, 4));

        AccessLogSummaryResponse response = useCase.execute(LocalDate.of(2026, 10, 23), LocalDate.of(2026, 10, 23), null);

        assertThat(response.total()).isEqualTo(6);
        assertThat(response.open()).isEqualTo(2);
        assertThat(response.loggedOut()).isEqualTo(3);
        assertThat(response.expired()).isEqualTo(1);
        assertThat(response.activeUsers()).isEqualTo(4);

        ArgumentCaptor<SessionSearchCriteria> captor = ArgumentCaptor.forClass(SessionSearchCriteria.class);
        verify(userSessionRepository).countByStatus(captor.capture());
        SessionSearchCriteria criteria = captor.getValue();
        assertThat(criteria.fromUtc()).isEqualTo(LocalDateTime.of(2026, 10, 23, 3, 0));
        assertThat(criteria.toUtcExclusive()).isEqualTo(LocalDateTime.of(2026, 10, 24, 3, 0));
        assertThat(criteria.status()).isNull();
        assertThat(criteria.nowUtc()).isEqualTo(NOW_UTC);
    }

    @Test
    void closesExpiredSessionsBeforeCounting() {
        when(userSessionRepository.countByStatus(any())).thenReturn(new SessionStatusCounts(0, 0, 0, 0, 0));

        useCase.execute(null, null, 7L);

        InOrder order = inOrder(userSessionRepository);
        order.verify(userSessionRepository).closeExpired(NOW_UTC);
        order.verify(userSessionRepository).countByStatus(any());
    }

    @Test
    void rejectsInvertedPeriod() {
        assertThatThrownBy(() -> useCase.execute(LocalDate.of(2026, 10, 24), LocalDate.of(2026, 10, 23), null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(userSessionRepository);
    }
}
