package com.vetcare.service;

/** Todos los servicios de la aplicación, creados una sola vez en {@code App} y entregados a las pantallas. */
public record AppServices(
        OwnerService owners,
        PetService pets,
        AppointmentService appointments,
        PetCatalog catalog,
        ReportService reports, ServiceCatalog serviceCatalog) {
}
