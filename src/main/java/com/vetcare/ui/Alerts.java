package com.vetcare.ui;

import com.vetcare.exception.DomainException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

/** Mensajes amables para el usuario. Es el único lugar donde se convierte una excepción en pantalla. */
public final class Alerts {

    private static final Logger LOGGER = Logger.getLogger(Alerts.class.getName());
    private static final String UNEXPECTED_ERROR = "Ocurrió un error inesperado. Intenta de nuevo.";

    private Alerts() { }

    public static void info(String message) {
        show(Alert.AlertType.INFORMATION, message);
    }

    public static void error(String message) {
        show(Alert.AlertType.ERROR, message);
    }

    public static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        Styles.apply(alert);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.YES;
    }

    /**
     * Ejecuta la acción de un botón. Las excepciones del dominio se muestran con su mensaje;
     * cualquier otro fallo se registra y se muestra un texto genérico.
     */
    public static void run(Runnable action) {
        try {
            action.run();
        } catch (DomainException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error inesperado en la interfaz", e);
            error(UNEXPECTED_ERROR);
        }
    }

    private static void show(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.setHeaderText(null);
        Styles.apply(alert);
        alert.showAndWait();
    }
}
