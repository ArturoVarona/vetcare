
package com.vetcare;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.vetcare.domain.Permission;
import com.vetcare.domain.Role;
import com.vetcare.domain.User;

class RolePermissionTest {

    @Test
    void administradorPuedeAdministrarServicios() {
        assertTrue(Role.ADMIN.hasPermission(
                Permission.MANAGE_SERVICES));
    }

    @Test
    void recepcionistaNoPuedeAdministrarServicios() {
        assertFalse(Role.RECEPTIONIST.hasPermission(
                Permission.MANAGE_SERVICES));
    }

    @Test
    void veterinarioNoPuedeAdministrarServicios() {
        assertFalse(Role.VET.hasPermission(
                Permission.MANAGE_SERVICES));
    }

    @Test
    void todosPuedenConsultarServicios() {
        for (Role role : Role.values()) {
            assertTrue(role.hasPermission(
                    Permission.VIEW_SERVICES));
        }
    }

    @Test
    void recepcionistaPuedeProcesarCobros() {
        assertTrue(Role.RECEPTIONIST.hasPermission(
                Permission.PROCESS_PAYMENTS));
    }

    @Test
    void veterinarioPuedeAtenderCitas() {
        assertTrue(Role.VET.hasPermission(
                Permission.ATTEND_APPOINTMENTS));
    }

    @Test
    void recepcionistaNoPuedeConsultarReportesFinancieros() {
        assertFalse(Role.RECEPTIONIST.hasPermission(
                Permission.VIEW_FINANCIAL_REPORTS));
    }

    @Test
    void usuarioInactivoNoTienePermisos() {
        User user = new User(
                UUID.randomUUID(),
                "admin",
                "Administrador de prueba",
                Role.ADMIN,
                false
        );

        assertFalse(user.hasPermission(
                Permission.MANAGE_SERVICES));
    }
}
