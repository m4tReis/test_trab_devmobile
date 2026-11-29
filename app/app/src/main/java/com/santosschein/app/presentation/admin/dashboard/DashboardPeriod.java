package com.santosschein.app.presentation.admin.dashboard;

import java.time.LocalDate;

/**
 * Periodos do painel administrativo (sempre terminando hoje).
 */
public enum DashboardPeriod {
    TODAY(1),
    LAST_7_DAYS(7),
    LAST_30_DAYS(30);

    private final int days;

    DashboardPeriod(int days) {
        this.days = days;
    }

    public int getDays() {
        return days;
    }

    public LocalDate startFrom(LocalDate today) {
        return today.minusDays(days - 1L);
    }
}
