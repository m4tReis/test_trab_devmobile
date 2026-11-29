package com.santosschein.app.domain.model;

import java.util.Locale;

/**
 * Situacao de um acesso no historico (RF11/RF12). Mesmos valores da API.
 */
public enum AccessLogStatus {
    /** Sessao valida, sem logout. */
    EM_ABERTO,
    /** Saida confirmada pelo servidor. */
    LOGOUT,
    /** Sessao encerrada pela validade, sem horario de logout. */
    EXPIRADA;

    /**
     * @return a situacao correspondente, ou nulo para um valor desconhecido.
     */
    public static AccessLogStatus from(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (AccessLogStatus status : values()) {
            if (status.name().equals(normalized)) {
                return status;
            }
        }
        return null;
    }
}
