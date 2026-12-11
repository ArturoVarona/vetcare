package com.vetcare.util;

import com.vetcare.exception.BusinessRule;

/** Utilidades para leer y validar lo que el usuario escribe en los formularios. */
public final class Inputs {

    private Inputs() { }

    /** Convierte un texto en un identificador numérico positivo, o lanza una regla de negocio. */
    public static long requireId(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            throw new BusinessRule(fieldName + " es obligatorio");
        }
        try {
            long value = Long.parseLong(text.trim());
            if (value <= 0) {
                throw new BusinessRule(fieldName + " debe ser mayor que cero");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new BusinessRule(fieldName + " debe ser un número entero");
        }
    }

    public static String blankToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }

    /** Texto en minúsculas y sin espacios en los extremos; nunca devuelve null. */
    public static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase();
    }

    /** Busca una aguja ya normalizada dentro de un valor que puede ser null. */
    public static boolean contains(String value, String normalizedNeedle) {
        return value != null && value.toLowerCase().contains(normalizedNeedle);
    }
}
