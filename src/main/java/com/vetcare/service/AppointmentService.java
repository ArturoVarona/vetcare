
package com.vetcare.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.logging.Logger;

import com.vetcare.config.DatabaseConnection;
import com.vetcare.config.TransactionManager;
import com.vetcare.domain.Appointment;
import com.vetcare.domain.AppointmentStatus;
import com.vetcare.exception.BusinessRule;
import com.vetcare.exception.EntityNotFound;
import com.vetcare.repository.AppointmentRepository;
import com.vetcare.repository.PetRepository;
import com.vetcare.strategy.FeeStrategy;

public class AppointmentService {

    private final DatabaseConnection billingDb;

    private static final Logger LOGGER =
            Logger.getLogger(AppointmentService.class.getName());

    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;
    private final FeeStrategy feeStrategy;
    private final TransactionManager transactionManager;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PetRepository petRepository,
            FeeStrategy feeStrategy,
            DatabaseConnection db) {

        this.appointmentRepository = appointmentRepository;
        this.petRepository = petRepository;
        this.feeStrategy = feeStrategy;
        this.billingDb = db;

        this.transactionManager = db == null
                ? null
                : new TransactionManager(db.getConnection());
    }

    public Appointment schedule(
            long petId,
            long vetId,
            OffsetDateTime when,
            String reason) {

        petRepository.findById(petId)
                .orElseThrow(() ->
                        new EntityNotFound("Mascota no encontrada: " + petId));

        if (when == null) {
            throw new BusinessRule("La fecha y hora son obligatorias");
        }

        if (reason == null || reason.isBlank()) {
            throw new BusinessRule("El motivo es obligatorio");
        }

        if (when.isBefore(OffsetDateTime.now())) {
            throw new BusinessRule("La cita debe ser en una fecha futura");
        }

        boolean ocupado = appointmentRepository.findByTimeSlot(when)
                .stream()
                .anyMatch(a -> a.getVetId() == vetId
                        && a.getStatus() != AppointmentStatus.CANCELLED);

        if (ocupado) {
            throw new BusinessRule(
                    "Ya hay una cita agendada en ese horario");
        }

        Appointment appointment =
                new Appointment(petId, vetId, when, reason.trim());

        appointmentRepository.save(appointment);

        LOGGER.info("Cita agendada correctamente");

        return appointment;
    }

    public Appointment findById(long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFound("Cita no encontrada: " + id));
    }

    public List<Appointment> findAll() {
        return appointmentRepository.findAll();
    }

    public void cancel(long id) {

        Appointment appointment = findById(id);

        appointment.cancel();
        appointmentRepository.update(appointment);

        LOGGER.info("Cita cancelada correctamente");
    }

    public Appointment attend(long id) {

        Appointment appointment = findById(id);

        appointment.complete();
        appointment.setFee(feeStrategy.calculate(appointment));

        appointmentRepository.update(appointment);

        LOGGER.info("Cita atendida y cobrada correctamente");

        return appointment;
    }

    public Appointment registerAndCharge(
            long petId,
            long vetId,
            String reason) {

        if (transactionManager == null) {
            throw new IllegalStateException(
                    "El gestor de transacciones no está configurado");
        }

        if (reason == null || reason.isBlank()) {
            throw new BusinessRule("El motivo es obligatorio");
        }

        Appointment result = transactionManager.execute(() -> {

            petRepository.findById(petId)
                    .orElseThrow(() ->
                            new EntityNotFound("Mascota no encontrada: " + petId));

            Appointment appointment = new Appointment(
                    petId,
                    vetId,
                    OffsetDateTime.now(),
                    reason.trim());

            appointmentRepository.save(appointment);

            appointment.complete();
            appointment.setFee(feeStrategy.calculate(appointment));

            appointmentRepository.update(appointment);

            return appointment;
        });

        LOGGER.info("Cita atendida y cobrada correctamente");

        return result;
    }

    public Appointment attend(
            long id,
            List<com.vetcare.domain.AppointmentServiceItem> items) {

        requireBilling();

        return transactionManager.execute(() -> {

            lockAppointment(id);

            Appointment appointment = findById(id);

            appointment.complete();

            applyServices(appointment, items);

            appointmentRepository.update(appointment);

            return appointment;
        });
    }

    public Appointment registerAndCharge(
            long petId,
            long vetId,
            String reason,
            List<com.vetcare.domain.AppointmentServiceItem> items) {

        requireBilling();

        if (reason == null || reason.isBlank()) {
            throw new BusinessRule("El motivo es obligatorio");
        }

        return transactionManager.execute(() -> {

            petRepository.findById(petId)
                    .orElseThrow(() ->
                            new EntityNotFound("Mascota no encontrada"));

            Appointment appointment = new Appointment(
                    petId,
                    vetId,
                    OffsetDateTime.now(),
                    reason.trim());

            appointmentRepository.save(appointment);

            appointment.complete();

            applyServices(appointment, items);

            appointmentRepository.update(appointment);

            return appointment;
        });
    }

    private void requireBilling() {

        if (transactionManager == null || billingDb == null) {
            throw new IllegalStateException(
                    "El sistema de cobros no esta configurado");
        }
    }

    private void lockAppointment(long id) {

        String sql = """
                SELECT id FROM public.appointments
                WHERE id = ?
                FOR UPDATE
                """;

        try (var ps = billingDb.getConnection()
                .prepareStatement(sql)) {

            ps.setLong(1, id);

            try (var rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new EntityNotFound("Cita no encontrada");
                }
            }

        } catch (java.sql.SQLException e) {

            throw new com.vetcare.exception.DataAccessException(
                    "No se pudo bloquear la cita", e);
        }
    }

    private void applyServices(
            Appointment appointment,
            List<com.vetcare.domain.AppointmentServiceItem> items) {

        if (items == null || items.isEmpty()) {
            throw new BusinessRule(
                    "Seleccione al menos un servicio");
        }

        var verified = new java.util.ArrayList<
                com.vetcare.domain.AppointmentServiceItem>();

        var ids = new java.util.HashSet<Long>();

        String sql = """
                SELECT name, price, active
                FROM public.services
                WHERE id = ?
                FOR SHARE
                """;

        try (var ps = billingDb.getConnection()
                .prepareStatement(sql)) {

            for (var item : items) {

                if (!ids.add(item.serviceId())) {
                    throw new BusinessRule("Servicio duplicado");
                }

                ps.setLong(1, item.serviceId());

                try (var rs = ps.executeQuery()) {

                    if (!rs.next() || !rs.getBoolean("active")) {

                        throw new BusinessRule(
                                "Un servicio ya no esta disponible");
                    }

                    var appliedPrice = item.unitPrice();

                    if (appliedPrice == null
                            || appliedPrice.signum() < 0
                            || appliedPrice.scale() > 2
                            || appliedPrice.compareTo(
                                new java.math.BigDecimal("99999999.99")) > 0) {

                        throw new BusinessRule(
                                "El precio introducido no es valido");
                    }

                    if (item.quantity() < 1 || item.quantity() > 100) {
                        throw new BusinessRule("Cantidad invalida");
                    }

                    verified.add(
                            new com.vetcare.domain.AppointmentServiceItem(
                                    item.serviceId(),
                                    rs.getString("name"),
                                    item.quantity(),
                                    appliedPrice));
                }
            }

        } catch (java.sql.SQLException e) {

            throw new com.vetcare.exception.DataAccessException(
                    "No se pudieron verificar los precios", e);
        }

        var strategy =
                new com.vetcare.strategy.ServiceFeeStrategy(verified);

        var total = strategy.calculate(appointment);

        if (total.compareTo(
                new java.math.BigDecimal("99999999.99")) > 0) {

            throw new BusinessRule(
                    "El total supera el limite permitido");
        }

        appointment.setFee(total);

        var repository =
                new com.vetcare.repository.jdbc
                        .JdbcAppointmentServiceItemRepository(billingDb);

        repository.saveAll(appointment.getId(), verified);
    }

    public List<com.vetcare.domain.Veterinarian> findVeterinarians() {

        requireBilling();

        return new com.vetcare.repository.jdbc
                .JdbcVetRepository(billingDb)
                .findAll();
    }

    public Appointment schedule(
            long petId,
            long vetId,
            OffsetDateTime when,
            String reason,
            List<com.vetcare.domain.AppointmentServiceItem> items) {

        requireBilling();

        return transactionManager.execute(() -> {

            if (items == null || items.isEmpty()) {
                throw new BusinessRule(
                        "Seleccione al menos un servicio");
            }

            var ids = new java.util.HashSet<Long>();
            var verified = new java.util.ArrayList<
                    com.vetcare.domain.AppointmentServiceItem>();

            var total = java.math.BigDecimal.ZERO;

            String sql = """
                    SELECT name, active
                    FROM public.services
                    WHERE id = ?
                    FOR SHARE
                    """;

            try (var ps = billingDb.getConnection()
                    .prepareStatement(sql)) {

                for (var item : items) {

                    if (!ids.add(item.serviceId())) {
                        throw new BusinessRule("Servicio duplicado");
                    }

                    if (item.quantity() < 1
                            || item.quantity() > 100
                            || item.unitPrice().signum() < 0
                            || item.unitPrice().scale() > 2
                            || item.unitPrice().compareTo(
                                new java.math.BigDecimal(
                                    "99999999.99")) > 0) {

                        throw new BusinessRule(
                                "Precio o cantidad invalida");
                    }

                    ps.setLong(1, item.serviceId());

                    try (var rs = ps.executeQuery()) {

                        if (!rs.next()
                                || !rs.getBoolean("active")) {

                            throw new BusinessRule(
                                    "Servicio no disponible");
                        }

                        verified.add(
                            new com.vetcare.domain.AppointmentServiceItem(
                                item.serviceId(),
                                rs.getString("name"),
                                item.quantity(),
                                item.unitPrice()));
                    }

                    total = total.add(item.subtotal());
                }

            } catch (java.sql.SQLException e) {

                throw new com.vetcare.exception.DataAccessException(
                        "No se pudieron verificar los servicios", e);
            }

            if (total.compareTo(
                    new java.math.BigDecimal("99999999.99")) > 0) {

                throw new BusinessRule(
                        "El presupuesto supera el limite permitido");
            }

            Appointment appointment = schedule(
                    petId, vetId, when, reason);

            new com.vetcare.repository.jdbc
                    .JdbcAppointmentEstimateRepository(billingDb)
                    .saveAll(appointment.getId(), verified);

            return appointment;
        });
    }

    public List<com.vetcare.domain.AppointmentServiceItem>
            findEstimate(long appointmentId) {

        requireBilling();

        return new com.vetcare.repository.jdbc
                .JdbcAppointmentEstimateRepository(billingDb)
                .findByAppointmentId(appointmentId);
    }
}
