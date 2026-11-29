package com.santosschein.app.presentation.admin;

import com.santosschein.app.domain.model.AccessLogStatus;

import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Textos da area administrativa. Os horarios sao exibidos no fuso America/Sao_Paulo,
 * com data e hora separadas, como pede a Parte 3 do relatorio.
 */
public final class AdminFormatters {

    public static final ZoneId DISPLAY_ZONE = ZoneId.of("America/Sao_Paulo");
    public static final String DASH = "—";

    private static final Locale PT_BR = new Locale("pt", "BR");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss", PT_BR);
    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM", PT_BR);
    private static final DateTimeFormatter LONG_DAY = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR);

    private AdminFormatters() {
    }

    public static LocalDate today() {
        return LocalDate.now(DISPLAY_ZONE);
    }

    /**
     * @return dd/MM/aaaa no fuso de Sao Paulo, ou um traco quando o instante nao foi registrado.
     */
    public static String date(Instant instant) {
        return instant == null ? DASH : DATE.format(instant.atZone(DISPLAY_ZONE));
    }

    /**
     * @return HH:mm:ss no fuso de Sao Paulo, ou um traco quando o instante nao foi registrado.
     */
    public static String time(Instant instant) {
        return instant == null ? DASH : TIME.format(instant.atZone(DISPLAY_ZONE));
    }

    public static String dateTime(Instant instant) {
        return instant == null ? DASH : date(instant) + " às " + time(instant);
    }

    public static String statusLabel(AccessLogStatus status) {
        if (status == null) {
            return DASH;
        }
        switch (status) {
            case EM_ABERTO:
                return "Em aberto";
            case LOGOUT:
                return "Saída confirmada";
            case EXPIRADA:
            default:
                return "Expirada";
        }
    }

    /**
     * Iniciais do primeiro e do ultimo nome ("Ana Silva" vira "AS").
     */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase(PT_BR);
    }

    public static String firstName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "";
        }
        return name.trim().split("\\s+")[0];
    }

    /**
     * "Domingo, 29 de novembro".
     */
    public static String longDay(LocalDate date) {
        String text = LONG_DAY.format(date);
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(PT_BR) + text.substring(1);
    }

    /**
     * Texto do filtro de periodo: "Hoje", "Últimos 7 dias", "23/10 – 29/10"...
     */
    public static String period(LocalDate from, LocalDate to, LocalDate today) {
        if (from == null && to == null) {
            return "Todo o período";
        }
        if (from != null && from.equals(to)) {
            return from.equals(today) ? "Hoje" : DATE.format(from);
        }
        if (from != null && today.equals(to)) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
            if (days == 7 || days == 30) {
                return "Últimos " + days + " dias";
            }
        }
        if (from == null) {
            return "Até " + DATE.format(to);
        }
        if (to == null) {
            return "Desde " + DATE.format(from);
        }
        boolean sameYear = from.getYear() == today.getYear() && to.getYear() == today.getYear();
        DateTimeFormatter format = sameYear ? DAY_MONTH : DATE;
        return format.format(from) + " – " + format.format(to);
    }

    /**
     * "1 acesso", "12 acessos".
     */
    public static String count(long value, String singular, String plural) {
        return value + " " + (value == 1 ? singular : plural);
    }

    /**
     * Chave de busca sem acentos e sem diferenca de maiusculas ("João" e "joao" se encontram).
     */
    public static String searchKey(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .toLowerCase(Locale.ROOT);
    }
}
