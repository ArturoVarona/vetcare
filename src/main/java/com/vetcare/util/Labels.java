package com.vetcare.util;

import com.vetcare.domain.AppointmentStatus;
import com.vetcare.domain.Role;
import com.vetcare.domain.Species;
import java.math.BigDecimal;

/** Textos en español para mostrar los enumerados del dominio (el código sigue en inglés). */
public final class Labels {

    private static final String CURRENCY_SYMBOL = "B/. ";

    private Labels() { }

    public static String species(Species species) {
        return switch (species) {
            case DOG -> "Perro";
            case CAT -> "Gato";
            case BIRD -> "Ave";
            case OTHER -> "Otro";
        };
    }

    public static String status(AppointmentStatus status) {
        return switch (status) {
            case SCHEDULED -> "Programada";
            case DONE -> "Atendida";
            case CANCELLED -> "Cancelada";
        };
    }

    public static String role(Role role) {
        return switch (role) {
            case ADMIN -> "Administrador";
            case VET -> "Veterinario";
            case RECEPTIONIST -> "Recepcionista";
        };
    }

    public static String money(BigDecimal amount) {
        return CURRENCY_SYMBOL + Money.plain(amount);
    }
}
