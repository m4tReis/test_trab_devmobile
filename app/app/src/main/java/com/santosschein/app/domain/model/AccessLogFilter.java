package com.santosschein.app.domain.model;

import java.time.LocalDate;

import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * Filtros do historico de acessos: periodo (datas locais, inclusivas), usuario e situacao.
 * Campos nulos significam "todos". Imutavel: cada alteracao cria um novo filtro.
 */
@Getter
@EqualsAndHashCode
public final class AccessLogFilter {

    /** Periodo padrao da consulta: os ultimos 7 dias, incluindo hoje. */
    public static final int DEFAULT_DAYS = 7;

    private final LocalDate from;
    private final LocalDate to;
    private final String userId;
    /** Nome exibido no filtro de usuario. */
    private final String userName;
    private final AccessLogStatus status;

    public AccessLogFilter(LocalDate from, LocalDate to, String userId, String userName, AccessLogStatus status) {
        this.from = from;
        this.to = to;
        this.userId = userId;
        this.userName = userId == null ? null : userName;
        this.status = status;
    }

    public static AccessLogFilter lastDays(int days, LocalDate today) {
        int safeDays = Math.max(days, 1);
        return new AccessLogFilter(today.minusDays(safeDays - 1L), today, null, null, null);
    }

    public static AccessLogFilter defaultFor(LocalDate today) {
        return lastDays(DEFAULT_DAYS, today);
    }

    public AccessLogFilter withPeriod(LocalDate newFrom, LocalDate newTo) {
        return new AccessLogFilter(newFrom, newTo, userId, userName, status);
    }

    public AccessLogFilter withUser(String newUserId, String newUserName) {
        return new AccessLogFilter(from, to, newUserId, newUserName, status);
    }

    public AccessLogFilter withStatus(AccessLogStatus newStatus) {
        return new AccessLogFilter(from, to, userId, userName, newStatus);
    }

    public boolean hasUser() {
        return userId != null;
    }

    public boolean hasInvertedPeriod() {
        return from != null && to != null && from.isAfter(to);
    }
}
