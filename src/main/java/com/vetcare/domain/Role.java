
package com.vetcare.domain;

import java.util.Set;

public enum Role {

    ADMIN(Set.of(
            Permission.VIEW_SERVICES,
            Permission.MANAGE_SERVICES,
            Permission.VIEW_OWNERS,
            Permission.CREATE_OWNERS,
            Permission.UPDATE_OWNERS,
            Permission.DELETE_OWNERS,
            Permission.VIEW_PETS,
            Permission.CREATE_PETS,
            Permission.UPDATE_PETS,
            Permission.DELETE_PETS,
            Permission.VIEW_APPOINTMENTS,
            Permission.CREATE_APPOINTMENTS,
            Permission.CANCEL_APPOINTMENTS,
            Permission.CREATE_ESTIMATES,
            Permission.PROCESS_PAYMENTS,
            Permission.VIEW_REPORTS,
            Permission.VIEW_FINANCIAL_REPORTS,
            Permission.EXPORT_REPORTS,
            Permission.MANAGE_USERS
    )),

    VET(Set.of(
            Permission.VIEW_SERVICES,
            Permission.VIEW_OWNERS,
            Permission.VIEW_PETS,
            Permission.VIEW_APPOINTMENTS,
            Permission.ATTEND_APPOINTMENTS,
            Permission.VIEW_REPORTS
    )),

    RECEPTIONIST(Set.of(
            Permission.VIEW_SERVICES,
            Permission.VIEW_OWNERS,
            Permission.CREATE_OWNERS,
            Permission.UPDATE_OWNERS,
            Permission.VIEW_PETS,
            Permission.CREATE_PETS,
            Permission.UPDATE_PETS,
            Permission.VIEW_APPOINTMENTS,
            Permission.CREATE_APPOINTMENTS,
            Permission.CANCEL_APPOINTMENTS,
            Permission.CREATE_ESTIMATES,
            Permission.PROCESS_PAYMENTS,
            Permission.VIEW_REPORTS
    ));

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = Set.copyOf(permissions);
    }

    public boolean hasPermission(Permission permission) {
        return permissions.contains(permission);
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }
}
