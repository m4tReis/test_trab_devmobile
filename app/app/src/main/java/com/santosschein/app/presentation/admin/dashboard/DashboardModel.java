package com.santosschein.app.presentation.admin.dashboard;

import com.santosschein.app.domain.model.AccessLog;
import com.santosschein.app.domain.model.AccessSummary;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import lombok.Getter;

/**
 * Dados do painel: totais do periodo, acessos recentes e contas cadastradas.
 */
@Getter
public final class DashboardModel {

    private final DashboardPeriod period;
    private final LocalDate from;
    private final LocalDate to;
    private final AccessSummary summary;
    private final List<AccessLog> recentAccesses;
    private final int registeredUsers;
    private final int administrators;

    public DashboardModel(
            DashboardPeriod period,
            LocalDate from,
            LocalDate to,
            AccessSummary summary,
            List<AccessLog> recentAccesses,
            int registeredUsers,
            int administrators
    ) {
        this.period = period;
        this.from = from;
        this.to = to;
        this.summary = summary;
        this.recentAccesses = recentAccesses == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(recentAccesses);
        this.registeredUsers = registeredUsers;
        this.administrators = administrators;
    }
}
