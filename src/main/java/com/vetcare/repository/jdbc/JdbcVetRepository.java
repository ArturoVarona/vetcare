package com.vetcare.repository.jdbc;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.vetcare.config.DatabaseConnection;
import com.vetcare.domain.Veterinarian;
import com.vetcare.exception.DataAccessException;

public class JdbcVetRepository {

    private final DatabaseConnection db;

    public JdbcVetRepository(DatabaseConnection db) {
        this.db = db;
    }

    public List<Veterinarian> findAll() {

        String sql = """
                SELECT id, full_name
                FROM public.vets
                ORDER BY full_name
                """;

        List<Veterinarian> vets = new ArrayList<>();

        try (var ps = db.getConnection().prepareStatement(sql);
             var rs = ps.executeQuery()) {

            while (rs.next()) {

                vets.add(new Veterinarian(
                        rs.getLong("id"),
                        rs.getString("full_name")));
            }

            return List.copyOf(vets);

        } catch (SQLException e) {

            throw new DataAccessException(
                    "No se pudieron consultar los veterinarios", e);
        }
    }
}