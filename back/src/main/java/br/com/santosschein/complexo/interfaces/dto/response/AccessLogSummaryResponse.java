package br.com.santosschein.complexo.interfaces.dto.response;

/**
 * Totais do historico de acessos (painel do administrador no app).
 *
 * @param total       acessos (logins) no periodo.
 * @param open        sessoes em aberto (EM_ABERTO).
 * @param loggedOut   sessoes com saida confirmada (LOGOUT).
 * @param expired     sessoes expiradas (EXPIRADA).
 * @param activeUsers usuarios diferentes que entraram no periodo.
 */
public record AccessLogSummaryResponse(
        long total,
        long open,
        long loggedOut,
        long expired,
        long activeUsers
) {
}
