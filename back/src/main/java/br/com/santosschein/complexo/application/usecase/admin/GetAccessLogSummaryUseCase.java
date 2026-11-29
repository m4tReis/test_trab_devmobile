package br.com.santosschein.complexo.application.usecase.admin;

import br.com.santosschein.complexo.domain.model.SessionSearchCriteria;
import br.com.santosschein.complexo.domain.model.SessionStatusCounts;
import br.com.santosschein.complexo.domain.repository.UserSessionRepository;
import br.com.santosschein.complexo.interfaces.dto.response.AccessLogSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Painel do administrador no app: totais do historico de acessos por situacao, para o mesmo
 * periodo e usuario aceitos pela consulta do historico. Somente leitura.
 */
@Service
@RequiredArgsConstructor
public class GetAccessLogSummaryUseCase {

    private final UserSessionRepository userSessionRepository;
    private final Clock clock;

    @Transactional
    public AccessLogSummaryResponse execute(LocalDate from, LocalDate to, Long userId) {
        LocalDateTime nowUtc = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        SessionSearchCriteria criteria = AccessLogFilters.criteria(from, to, userId, null, false, nowUtc);

        userSessionRepository.closeExpired(nowUtc);
        SessionStatusCounts counts = userSessionRepository.countByStatus(criteria);

        return new AccessLogSummaryResponse(
                counts.total(),
                counts.open(),
                counts.loggedOut(),
                counts.expired(),
                counts.activeUsers()
        );
    }
}
