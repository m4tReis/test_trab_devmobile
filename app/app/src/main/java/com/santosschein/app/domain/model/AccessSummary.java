package com.santosschein.app.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Totais do historico de acessos em um periodo (painel do administrador).
 */
@Getter
@AllArgsConstructor
public final class AccessSummary {

    private final long total;
    private final long open;
    private final long loggedOut;
    private final long expired;
    /** Usuarios diferentes que entraram no periodo. */
    private final long activeUsers;

    public long countOf(AccessLogStatus status) {
        if (status == null) {
            return total;
        }
        switch (status) {
            case EM_ABERTO:
                return open;
            case LOGOUT:
                return loggedOut;
            case EXPIRADA:
            default:
                return expired;
        }
    }
}
