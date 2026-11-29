package br.com.santosschein.complexo.application.usecase.admin;

import br.com.santosschein.complexo.domain.model.PageResult;
import br.com.santosschein.complexo.domain.model.SessionSearchCriteria;
import br.com.santosschein.complexo.domain.model.UserSession;
import br.com.santosschein.complexo.domain.repository.UserSessionRepository;
import br.com.santosschein.complexo.interfaces.dto.response.AccessLogPageResponse;
import br.com.santosschein.complexo.interfaces.dto.response.AccessLogResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * RF12: consulta somente leitura do historico de acessos, com filtro por periodo, usuario e situacao,
 * ordenacao pelo login e paginacao.
 * Antes da consulta, as sessoes vencidas sao encerradas como EXPIRACAO para a situacao ficar correta.
 */
@Service
@RequiredArgsConstructor
public class ListAccessLogsUseCase {

    public static final ZoneId DISPLAY_ZONE = AccessLogFilters.DISPLAY_ZONE;

    static final int DEFAULT_PAGE_SIZE = 20;
    static final int MAX_PAGE_SIZE = 100;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final UserSessionRepository userSessionRepository;
    private final Clock clock;

    /**
     * Consulta sem filtro de situacao, em ordem cronologica (o padrao da API).
     */
    @Transactional
    public AccessLogPageResponse execute(LocalDate from, LocalDate to, Long userId, Integer page, Integer size) {
        return execute(from, to, userId, null, null, page, size);
    }

    /**
     * @param status EM_ABERTO, LOGOUT ou EXPIRADA; nulo = todas.
     * @param order  "asc" (padrao, cronologica) ou "desc" (mais recentes primeiro, usada pelo app).
     */
    @Transactional
    public AccessLogPageResponse execute(
            LocalDate from,
            LocalDate to,
            Long userId,
            String status,
            String order,
            Integer page,
            Integer size
    ) {
        LocalDateTime nowUtc = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        SessionSearchCriteria criteria = AccessLogFilters.criteria(
                from,
                to,
                userId,
                AccessLogFilters.parseStatus(status),
                AccessLogFilters.parseNewestFirst(order),
                nowUtc
        );

        int pageNumber = page == null || page < 0 ? 0 : page;
        int pageSize = size == null || size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        userSessionRepository.closeExpired(nowUtc);
        PageResult<UserSession> result = userSessionRepository.search(criteria, pageNumber, pageSize);

        return new AccessLogPageResponse(
                result.items().stream().map(session -> toResponse(session, nowUtc)).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }

    private AccessLogResponse toResponse(UserSession session, LocalDateTime nowUtc) {
        return new AccessLogResponse(
                session.userId(),
                session.userName(),
                session.device(),
                isoUtc(session.loginAt()),
                localDate(session.loginAt()),
                localTime(session.loginAt()),
                isoUtc(session.logoutAt()),
                localDate(session.logoutAt()),
                localTime(session.logoutAt()),
                isoUtc(session.expiresAt()),
                isoUtc(session.closedAt()),
                session.statusAt(nowUtc).name()
        );
    }

    private static String isoUtc(LocalDateTime utc) {
        return utc == null ? null : utc.toInstant(ZoneOffset.UTC).toString();
    }

    private static String localDate(LocalDateTime utc) {
        return utc == null ? null : utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(DISPLAY_ZONE).format(DATE_FORMAT);
    }

    private static String localTime(LocalDateTime utc) {
        return utc == null ? null : utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(DISPLAY_ZONE).format(TIME_FORMAT);
    }
}
