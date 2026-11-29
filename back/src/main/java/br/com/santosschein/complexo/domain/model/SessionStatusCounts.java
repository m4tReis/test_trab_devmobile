package br.com.santosschein.complexo.domain.model;

/**
 * Totais do historico de acessos para os mesmos filtros de periodo e usuario.
 *
 * @param total       acessos (logins) no periodo.
 * @param open        sessoes em aberto.
 * @param loggedOut   sessoes com saida confirmada (LOGOUT).
 * @param expired     sessoes expiradas.
 * @param activeUsers usuarios diferentes que entraram no periodo.
 */
public record SessionStatusCounts(
        long total,
        long open,
        long loggedOut,
        long expired,
        long activeUsers
) {
}
