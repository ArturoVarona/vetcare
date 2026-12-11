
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
}
