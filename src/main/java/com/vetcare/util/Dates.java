package com.vetcare.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/** Fechas y horas de la clínica, siempre en la zona horaria de Panamá. */
public final class Dates {

    public static final ZoneId ZONE = ZoneId.of("America/Panama");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Dates() { }

    public static OffsetDateTime toOffset(LocalDate date, LocalTime time) {
        return ZonedDateTime.of(date, time, ZONE).toOffsetDateTime();
    }

    public static LocalDate toLocalDate(OffsetDateTime value) {
        return value.atZoneSameInstant(ZONE).toLocalDate();
    }

    public static String format(OffsetDateTime value) {
        return value == null ? "" : value.atZoneSameInstant(ZONE).format(DATE_TIME);
    }

    public static String format(LocalDate value) {
        return value == null ? "" : value.format(DATE);
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }
}
