package com.vetcare.repository.jdbc;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.vetcare.config.DatabaseConnection;
import com.vetcare.domain.AppointmentServiceItem;
import com.vetcare.exception.DataAccessException;

public class JdbcAppointmentEstimateRepository {

    private final DatabaseConnection db;

    public JdbcAppointmentEstimateRepository(
            DatabaseConnection db) {
        this.db = db;
    }

    public void saveAll(
            long appointmentId,
            List<AppointmentServiceItem> items) {

        String sql = """
                INSERT INTO public.appointment_estimates
                (appointment_id, service_id, service_name,
                 quantity, unit_price)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (var ps = db.getConnection()
                .prepareStatement(sql)) {

            for (var item : items) {

                ps.setLong(1, appointmentId);
                ps.setLong(2, item.serviceId());
                ps.setString(3, item.serviceName());
                ps.setInt(4, item.quantity());
                ps.setBigDecimal(5, item.unitPrice());

                ps.addBatch();
            }

            ps.executeBatch();

        } catch (SQLException e) {

            throw new DataAccessException(
                    "No se pudo guardar el presupuesto", e);
        }
    }

    public List<AppointmentServiceItem> findByAppointmentId(
            long appointmentId) {

        String sql = """
                SELECT service_id, service_name,
                       quantity, unit_price
                FROM public.appointment_estimates
                WHERE appointment_id = ?
                ORDER BY id
                """;

        List<AppointmentServiceItem> items =
                new ArrayList<>();

        try (var ps = db.getConnection()
                .prepareStatement(sql)) {

            ps.setLong(1, appointmentId);

            try (var rs = ps.executeQuery()) {

                while (rs.next()) {

                    items.add(new AppointmentServiceItem(
                            rs.getLong("service_id"),
                            rs.getString("service_name"),
                            rs.getInt("quantity"),
                            rs.getBigDecimal("unit_price")));
                }
            }

            return List.copyOf(items);

        } catch (SQLException e) {

            throw new DataAccessException(
                    "No se pudo consultar el presupuesto", e);
        }
    }
}