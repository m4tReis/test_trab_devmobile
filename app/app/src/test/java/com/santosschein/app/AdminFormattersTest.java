package com.santosschein.app;

import com.santosschein.app.domain.model.AccessLogStatus;
import com.santosschein.app.presentation.admin.AdminFormatters;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

public class AdminFormattersTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 23);

    @Test
    public void showsDateAndTimeSeparatelyInSaoPauloTime() {
        // Exemplo da Parte 3: login de A1 as 19:00 de 23/10/2026 (22:00 UTC).
        Instant login = Instant.parse("2026-10-23T22:00:00Z");

        assertEquals("23/10/2026", AdminFormatters.date(login));
        assertEquals("19:00:00", AdminFormatters.time(login));
        assertEquals("23/10/2026 às 19:00:00", AdminFormatters.dateTime(login));
    }

    @Test
    public void sessionCrossingMidnightKeepsTheLocalDate() {
        // 02:30 UTC de 24/10 ainda e 23:30 de 23/10 em Sao Paulo.
        assertEquals("23/10/2026", AdminFormatters.date(Instant.parse("2026-10-24T02:30:00Z")));
    }

    @Test
    public void missingLogoutIsShownAsDash() {
        assertEquals("—", AdminFormatters.date(null));
        assertEquals("—", AdminFormatters.time(null));
    }

    @Test
    public void statusLabelsFollowTheReport() {
        assertEquals("Em aberto", AdminFormatters.statusLabel(AccessLogStatus.EM_ABERTO));
        assertEquals("Saída confirmada", AdminFormatters.statusLabel(AccessLogStatus.LOGOUT));
        assertEquals("Expirada", AdminFormatters.statusLabel(AccessLogStatus.EXPIRADA));
    }

    @Test
    public void periodLabels() {
        assertEquals("Hoje", AdminFormatters.period(TODAY, TODAY, TODAY));
        assertEquals("Últimos 7 dias", AdminFormatters.period(TODAY.minusDays(6), TODAY, TODAY));
        assertEquals("Últimos 30 dias", AdminFormatters.period(TODAY.minusDays(29), TODAY, TODAY));
        assertEquals("01/10 – 15/10", AdminFormatters.period(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15), TODAY));
        assertEquals("20/12/2025 – 05/01/2026",
                AdminFormatters.period(LocalDate.of(2025, 12, 20), LocalDate.of(2026, 1, 5), TODAY));
        assertEquals("Todo o período", AdminFormatters.period(null, null, TODAY));
    }

    @Test
    public void initialsCountsAndSearch() {
        assertEquals("AS", AdminFormatters.initials("Ana Silva"));
        assertEquals("AC", AdminFormatters.initials("  admin   da Silva   Complexo "));
        assertEquals("B", AdminFormatters.initials("Bruno"));
        assertEquals("?", AdminFormatters.initials(" "));
        assertEquals("1 acesso", AdminFormatters.count(1, "acesso", "acessos"));
        assertEquals("0 acessos", AdminFormatters.count(0, "acesso", "acessos"));
        assertEquals("joao conceicao", AdminFormatters.searchKey(" João Conceição "));
        assertEquals("Sexta-feira, 23 de outubro", AdminFormatters.longDay(TODAY));
    }
}
