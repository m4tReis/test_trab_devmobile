package com.santosschein.app.domain.model;

import java.io.Serializable;
import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Um acesso do historico (acesso_usuario da Parte 3): uma sessao autenticada com entrada e saida.
 * Os instantes estao em UTC; a tela converte para America/Sao_Paulo.
 */
@Getter
@AllArgsConstructor
public final class AccessLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String userId;
    private final String userName;
    /** Referencia opcional do aparelho (pode ser nula). */
    private final String device;
    private final Instant loginAt;
    /** Preenchido so no logout confirmado. */
    private final Instant logoutAt;
    private final Instant expiresAt;
    /** Encerramento por logout ou expiracao; nulo enquanto a sessao esta aberta. */
    private final Instant closedAt;
    private final AccessLogStatus status;
}
