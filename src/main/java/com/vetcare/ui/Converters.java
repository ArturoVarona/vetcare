package com.vetcare.ui;

import java.util.function.Function;
import javafx.util.StringConverter;

/** Convierte objetos del dominio en el texto que muestran los ComboBox. */
final class Converters {

    private Converters() { }

    static <T> StringConverter<T> of(Function<T, String> toText) {
        return new StringConverter<>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : toText.apply(value);
            }

            @Override
            public T fromString(String text) {
                return null;   // los ComboBox de la app no son editables
            }
        };
    }
}
