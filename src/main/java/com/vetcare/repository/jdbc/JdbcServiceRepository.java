package com.vetcare.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.vetcare.config.DatabaseConnection;
import com.vetcare.domain.VeterinaryService;
import com.vetcare.exception.DataAccessException;
import com.vetcare.repository.ServiceRepository;

public class JdbcServiceRepository implements ServiceRepository {

    private static final Logger LOGGER =
            Logger.getLogger(JdbcServiceRepository.class.getName());

    private final Connection connection;

    public JdbcServiceRepository(DatabaseConnection db) {
        this.connection = db.getConnection();
    }

    @Override
    public VeterinaryService save(VeterinaryService service) {

        String sql = """
                INSERT INTO public.services
                (name, description, price, active)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, service.getName());
            ps.setString(2, service.getDescription());
            ps.setBigDecimal(3, service.getPrice());
            ps.setBoolean(4, service.isActive());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No se genero el identificador");
                }
                service.setId(rs.getLong("id"));
            }

            return service;

        } catch (SQLException e) {
            throw databaseError("No se pudo guardar el servicio", e);
        }
    }

    @Override
    public Optional<VeterinaryService> findById(long id) {

        String sql = """
                SELECT id, name, description, price, active
                FROM public.services
                WHERE id = ?
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(mapRow(rs))
                        : Optional.empty();
            }

        } catch (SQLException e) {
            throw databaseError("No se pudo buscar el servicio", e);
        }
    }

    @Override
    public Optional<VeterinaryService> findByName(String name) {

        String sql = """
                SELECT id, name, description, price, active
                FROM public.services
                WHERE LOWER(TRIM(name)) = LOWER(TRIM(?))
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, name);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(mapRow(rs))
                        : Optional.empty();
            }

        } catch (SQLException e) {
            throw databaseError("No se pudo buscar el servicio", e);
        }
    }

    @Override
    public List<VeterinaryService> findAll() {
        return query("""
                SELECT id, name, description, price, active
                FROM public.services
                ORDER BY name
                """);
    }

    @Override
    public List<VeterinaryService> findActive() {
        return query("""
                SELECT id, name, description, price, active
                FROM public.services
                WHERE active = TRUE
                ORDER BY name
                """);
    }

    @Override
    public void update(VeterinaryService service) {

        String sql = """
                UPDATE public.services
                SET name = ?, description = ?, price = ?, active = ?
                WHERE id = ?
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, service.getName());
            ps.setString(2, service.getDescription());
            ps.setBigDecimal(3, service.getPrice());
            ps.setBoolean(4, service.isActive());
            ps.setLong(5, service.getId());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se actualizo el servicio");
            }

        } catch (SQLException e) {
            throw databaseError("No se pudo actualizar el servicio", e);
        }
    }

    private List<VeterinaryService> query(String sql) {

        List<VeterinaryService> services = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                services.add(mapRow(rs));
            }

            return services;

        } catch (SQLException e) {
            throw databaseError("No se pudieron consultar los servicios", e);
        }
    }

    private VeterinaryService mapRow(ResultSet rs) throws SQLException {
        return new VeterinaryService(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBigDecimal("price"),
                rs.getBoolean("active"));
    }

    private DataAccessException databaseError(String message, SQLException e) {
        LOGGER.log(Level.SEVERE,
                message + ". SQLState: {0}", e.getSQLState());

        return new DataAccessException(message, e);
    }
}
