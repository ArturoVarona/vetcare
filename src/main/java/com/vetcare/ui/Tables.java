package com.vetcare.ui;

import javafx.scene.control.Label;
import javafx.scene.control.TableView;

/** Ajustes comunes de todas las tablas de la aplicación. */
final class Tables {

    private Tables() { }

    /**
     * Las columnas se reparten todo el ancho (sin espacio vacío a la derecha) y,
     * si la tabla no tiene filas, se muestra un texto en español en vez del inglés por defecto.
     */
    @SuppressWarnings({"deprecation", "removal"})
    static void setUp(TableView<?> table, String emptyText) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        Label placeholder = new Label(emptyText);
        placeholder.getStyleClass().add("table-placeholder");
        table.setPlaceholder(placeholder);
    }
}
