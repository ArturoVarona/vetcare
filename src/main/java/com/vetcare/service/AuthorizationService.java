
package com.vetcare.service;

import com.vetcare.domain.Permission;
import com.vetcare.domain.User;
import com.vetcare.exception.BusinessRule;

public final class AuthorizationService {

    private AuthorizationService() {
    }

    public static void require(User user, Permission permission) {

        if (user == null || !user.isActive()) {
            throw new BusinessRule(
                    "No existe una sesión de usuario válida");
        }

        if (!user.hasPermission(permission)) {
            throw new BusinessRule(
                    "No tienes permisos para realizar esta operación");
        }
    }
}
