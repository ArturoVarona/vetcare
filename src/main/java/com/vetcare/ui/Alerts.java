
package com.vetcare.ui;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.vetcare.exception.DataAccessException;
import com.vetcare.exception.DomainException;
import com.vetcare.exception.BusinessRule;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

public final class Alerts {

    private static final Logger LOGGER =
            Logger.getLogger(Alerts.class.getName());

    private static final String UNEXPECTED_ERROR =
            "Ocurrió un error inesperado. Intenta de nuevo.";

    private static final String DATABASE_ERROR =
            "No se pudo completar la operación. Intenta de nuevo.";

    private Alerts() {
    }

    public static void info(String message) {
        show(Alert.AlertType.INFORMATION, message);
    }

    public static void error(String message) {
        show(Alert.AlertType.ERROR, message);
    }

    public static boolean confirm(String message) {
        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                message,
                ButtonType.YES,
                ButtonType.NO);

        alert.setHeaderText(null);
        Styles.apply(alert);

        Optional<ButtonType> answer = alert.showAndWait();

        return answer.isPresent()
                && answer.get() == ButtonType.YES;
    }

    public static void run(Runnable action) {
        try {
            action.run();

        } catch (BusinessRule e) {
            error(e.getMessage());

        } catch (DomainException e) {
            error(e.getMessage());

        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE,
                    "Error de acceso a datos: {0}",
                    e.getClass().getSimpleName());

            error(DATABASE_ERROR);

        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE,
                    "Error inesperado en la interfaz: {0}",
                    e.getClass().getSimpleName());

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
