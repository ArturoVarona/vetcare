package com.vetcare.repository.jdbc;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.vetcare.config.DatabaseConnection;
import com.vetcare.domain.AppointmentServiceItem;
import com.vetcare.exception.DataAccessException;

public class JdbcAppointmentServiceItemRepository {

    private static final Logger LOGGER =
            Logger.getLogger(
                    JdbcAppointmentServiceItemRepository.class.getName());

    private final DatabaseConnection db;

    public JdbcAppointmentServiceItemRepository(DatabaseConnection db) {
        this.db = db;
    }

    public void saveAll(long appointmentId,
                        List<AppointmentServiceItem> items) {

        String sql = """
                INSERT INTO public.appointment_services
                (appointment_id, service_id, service_name,
                 quantity, unit_price)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement ps =
                db.getConnection().prepareStatement(sql)) {

            for (AppointmentServiceItem item : items) {

                ps.setLong(1, appointmentId);
                ps.setLong(2, item.serviceId());
                ps.setString(3, item.serviceName());
                ps.setInt(4, item.quantity());
                ps.setBigDecimal(5, item.unitPrice());

                ps.addBatch();
            }

            ps.executeBatch();

        } catch (SQLException e) {

            LOGGER.log(Level.SEVERE,
                    "Error al guardar detalle del cobro. SQLState: {0}",
                    e.getSQLState());

            throw new DataAccessException(
                    "No se pudo guardar el detalle del cobro", e);
        }
    }
}