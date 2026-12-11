
package com.vetcare.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.vetcare.exception.DataAccessException;

public final class TransactionManager {

    private static final Logger LOGGER =
            Logger.getLogger(TransactionManager.class.getName());

    private final Connection connection;

    public TransactionManager(Connection connection) {
        this.connection = Objects.requireNonNull(connection);
    }

    public <T> T execute(Supplier<T> operation) {

        Objects.requireNonNull(operation);

        try {
            if (!connection.getAutoCommit()) {
                throw new IllegalStateException(
                        "Ya existe una transacción activa");
            }

            connection.setAutoCommit(false);

        } catch (SQLException e) {
            closeUnsafeConnection(e);

            throw new DataAccessException(
                    "No se pudo iniciar la transacción", e);
        }

        T result;

        try {
            result = operation.get();

        } catch (RuntimeException | Error e) {
            rollback(e);
            throw e;
        }

        try {
            connection.commit();

        } catch (SQLException e) {
            rollback(e);

            throw new DataAccessException(
                    "No se pudo confirmar el resultado de la transacción", e);
        }

        try {
            connection.setAutoCommit(true);

        } catch (SQLException e) {
            closeUnsafeConnection(e);

            throw new DataAccessException(
                    "La transacción fue confirmada, pero falló la conexión", e);
        }

        return result;
    }

    private void rollback(Throwable originalError) {

        try {
            connection.rollback();

        } catch (SQLException e) {
            originalError.addSuppressed(e);

            LOGGER.log(Level.SEVERE,
                    "Error durante rollback. SQLState: {0}",
                    e.getSQLState());

            closeUnsafeConnection(originalError);
            return;
        }

        try {
            connection.setAutoCommit(true);

        } catch (SQLException e) {
            originalError.addSuppressed(e);

            closeUnsafeConnection(originalError);
        }
    }

    private void closeUnsafeConnection(Throwable originalError) {

        LOGGER.severe(
                "Se intentará cerrar una conexión en estado inseguro");

        try {
            connection.close();

        } catch (SQLException e) {
            originalError.addSuppressed(e);

            LOGGER.log(Level.SEVERE,
                    "Error al cerrar la conexión. SQLState: {0}",
                    e.getSQLState());
        }
    }
}
