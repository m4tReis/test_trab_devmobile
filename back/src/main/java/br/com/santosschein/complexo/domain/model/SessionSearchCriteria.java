package br.com.santosschein.complexo.domain.model;

import java.time.LocalDateTime;

/**
 * Filtros da consulta do historico de acessos (RF12). Instantes em UTC.
 *
 * @param userId         usuario do acesso; nulo = todos.
 * @param fromUtc        inicio do periodo (inclusivo), comparado com o login.
 * @param toUtcExclusive fim do periodo (exclusivo), comparado com o login.
 * @param status         situacao da sessao; nulo = todas.
 * @param newestFirst    true = logins mais recentes primeiro; false = ordem cronologica.
 * @param nowUtc         referencia para separar "em aberto" de "expirada".
 */
public record SessionSearchCriteria(
        Long userId,
        LocalDateTime fromUtc,
        LocalDateTime toUtcExclusive,
        UserSession.SessionStatus status,
        boolean newestFirst,
        LocalDateTime nowUtc
) {

    /**
     * Mesmos filtros, sem o filtro de situacao (usado nos totais por situacao).
     */
    public SessionSearchCriteria withoutStatus() {
        return new SessionSearchCriteria(userId, fromUtc, toUtcExclusive, null, newestFirst, nowUtc);
    }
}
