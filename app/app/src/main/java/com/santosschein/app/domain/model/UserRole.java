package com.santosschein.app.domain.model;

import java.util.Locale;

/**
 * Perfil da conta (campo "perfil" da Parte 3). O cadastro publico sempre cria CLIENTE;
 * ADMIN e atribuido no servidor. O app usa o perfil so para escolher a area exibida:
 * a permissao continua sendo verificada pela API.
 */
public enum UserRole {
    CLIENTE,
    ADMIN;

    /**
     * Valor desconhecido ou ausente vira CLIENTE, o perfil com menos acesso.
     */
    public static UserRole from(String value) {
        if (value != null && ADMIN.name().equals(value.trim().toUpperCase(Locale.ROOT))) {
            return ADMIN;
        }
        return CLIENTE;
    }
}
