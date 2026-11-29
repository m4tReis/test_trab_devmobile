package br.com.santosschein.complexo.application.usecase.admin;

import br.com.santosschein.complexo.domain.model.SessionSearchCriteria;
import br.com.santosschein.complexo.domain.model.UserSession;
import br.com.santosschein.complexo.shared.exception.BusinessException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Locale;

/**
 * Conversao e validacao dos filtros da area administrativa, compartilhada pela lista e pelo resumo.
 * O periodo e informado em datas locais (America/Sao_Paulo) e convertido para UTC; "ate" e inclusivo.
 */
final class AccessLogFilters {

    static final ZoneId DISPLAY_ZONE = ZoneId.of("America/Sao_Paulo");

    private static final LocalDateTime OLDEST = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime NEWEST = LocalDateTime.of(9999, 12, 31, 0, 0);

    private AccessLogFilters() {
    }

    static SessionSearchCriteria criteria(
            LocalDate from,
            LocalDate to,
            Long userId,
            UserSession.SessionStatus status,
            boolean newestFirst,
            LocalDateTime nowUtc
    ) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException("Periodo invalido: a data inicial e posterior a data final.");
        }
        return new SessionSearchCriteria(
                userId,
                from == null ? OLDEST : startOfDayUtc(from),
                to == null ? NEWEST : startOfDayUtc(to.plusDays(1)),
                status,
                newestFirst,
                nowUtc
        );
    }

    /**
     * @return a situacao pedida, ou nulo (todas) quando o parametro nao foi informado.
     */
    static UserSession.SessionStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return UserSession.SessionStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("Situacao invalida. Use EM_ABERTO, LOGOUT ou EXPIRADA.");
        }
    }

    /**
     * @return true para "desc" (mais recentes primeiro); o padrao "asc" mantem a ordem cronologica.
     */
    static boolean parseNewestFirst(String order) {
        if (order == null || order.isBlank() || "asc".equalsIgnoreCase(order.trim())) {
            return false;
        }
        if ("desc".equalsIgnoreCase(order.trim())) {
            return true;
        }
        throw new BusinessException("Ordenacao invalida. Use asc ou desc.");
    }

    private static LocalDateTime startOfDayUtc(LocalDate date) {
        return date.atStartOfDay(DISPLAY_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }
}
