package com.vetcare.ui;

import java.net.URL;
import javafx.scene.control.Dialog;

/** Hoja de estilos de la aplicación. El resto de pantallas la cargan desde su FXML. */
public final class Styles {

    private static final String STYLESHEET_PATH = "/css/styles.css";

    private Styles() { }

    /** Aplica los estilos de VetCare a un cuadro de diálogo (los diálogos tienen su propia escena). */
    public static void apply(Dialog<?> dialog) {
        URL stylesheet = Styles.class.getResource(STYLESHEET_PATH);
        if (stylesheet != null) {
            dialog.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        }
    }
}
