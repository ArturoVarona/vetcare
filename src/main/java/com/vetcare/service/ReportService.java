package com.vetcare.service;

import com.vetcare.domain.Appointment;
import com.vetcare.domain.AppointmentStatus;
import com.vetcare.domain.Owner;
import com.vetcare.domain.Pet;
import com.vetcare.exception.BusinessRule;
import com.vetcare.util.Dates;
import com.vetcare.util.Labels;
import com.vetcare.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Los tres reportes de VetCare. Se arman con los servicios existentes, sin SQL propio. */
public class ReportService {

    private static final String TOTAL_LABEL = "TOTAL";
    private static final String NO_REASON = "Sin motivo";

    private final AppointmentService appointmentService;
    private final PetCatalog petCatalog;

    public ReportService(AppointmentService appointmentService, PetCatalog petCatalog) {
        this.appointmentService = appointmentService;
        this.petCatalog = petCatalog;
    }

    /** Todas las citas cuya fecha cae entre {@code from} y {@code to}, ambas incluidas. */
    public ReportData appointmentsByPeriod(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        PetCatalog.Snapshot directory = petCatalog.load();
        List<Appointment> inPeriod = appointmentService.findAll().stream()
                .filter(appointment -> isInPeriod(appointment, from, to))
                .sorted(Comparator.comparing(Appointment::getScheduledAt))
                .toList();

        List<String[]> rows = new ArrayList<>();
        for (Appointment appointment : inPeriod) {
            rows.add(new String[] {
                    String.valueOf(appointment.getId()),
                    Dates.format(appointment.getScheduledAt()),
                    directory.petLabel(appointment.getPetId()),
                    String.valueOf(appointment.getVetId()),
                    safe(appointment.getReason()),
                    Labels.status(appointment.getStatus()),
                    Money.plain(appointment.getFee())
            });
        }
        return new ReportData("Citas por período",
                List.of("ID", "Fecha y hora", "Mascota (dueño)", "Veterinario", "Motivo", "Estado", "Costo"),
                rows);
    }

    /** Cuántas mascotas tiene cada dueño y cuáles son. */
    public ReportData petsByOwner() {
        PetCatalog.Snapshot directory = petCatalog.load();
        Map<Long, List<Pet>> petsByOwner = directory.pets().stream()
                .collect(Collectors.groupingBy(Pet::getOwnerId));

        List<Owner> owners = new ArrayList<>(directory.owners());
        owners.sort(Comparator.comparing(Owner::getFullName, String.CASE_INSENSITIVE_ORDER));

        List<String[]> rows = new ArrayList<>();
        for (Owner owner : owners) {
            List<Pet> pets = petsByOwner.getOrDefault(owner.getId(), List.of());
            String names = pets.stream().map(Pet::getName).collect(Collectors.joining(", "));
            rows.add(new String[] {
                    owner.getFullName(), owner.getDocumentId(), String.valueOf(pets.size()), names
            });
        }
        return new ReportData("Mascotas por dueño",
                List.of("Dueño", "Documento", "Cantidad de mascotas", "Mascotas"), rows);
    }

    /** Suma de lo cobrado en citas atendidas, agrupado por motivo (el servicio prestado). */
    public ReportData revenueByService(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        Map<String, Totals> totalsByService = new HashMap<>();
        for (Appointment appointment : appointmentService.findAll()) {
            if (appointment.getStatus() != AppointmentStatus.DONE || !isInPeriod(appointment, from, to)) {
                continue;
            }
            String name = serviceName(appointment);
            totalsByService.computeIfAbsent(name.toLowerCase(), key -> new Totals(name))
                    .add(appointment.getFee());
        }

        List<Totals> sorted = new ArrayList<>(totalsByService.values());
        sorted.sort(Comparator.comparing((Totals totals) -> totals.total).reversed());

        List<String[]> rows = new ArrayList<>();
        int allCount = 0;
        BigDecimal allTotal = BigDecimal.ZERO;
        for (Totals totals : sorted) {
            rows.add(new String[] { totals.name, String.valueOf(totals.count), Money.plain(totals.total) });
            allCount += totals.count;
            allTotal = allTotal.add(totals.total);
        }
        rows.add(new String[] { TOTAL_LABEL, String.valueOf(allCount), Money.plain(allTotal) });
        return new ReportData("Ingresos por servicio",
                List.of("Servicio (motivo)", "Citas atendidas", "Ingresos"), rows);
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BusinessRule("Elige la fecha inicial y la final del período");
        }
        if (from.isAfter(to)) {
            throw new BusinessRule("La fecha inicial no puede ser posterior a la final");
        }
    }

    private boolean isInPeriod(Appointment appointment, LocalDate from, LocalDate to) {
        LocalDate day = Dates.toLocalDate(appointment.getScheduledAt());
        return !day.isBefore(from) && !day.isAfter(to);
    }

    private String serviceName(Appointment appointment) {
        String reason = appointment.getReason();
        return (reason == null || reason.isBlank()) ? NO_REASON : reason.trim();
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    /** Acumulador de un servicio: cuántas citas y cuánto dinero. */
    private static final class Totals {
        private final String name;
        private int count;
        private BigDecimal total = BigDecimal.ZERO;

        private Totals(String name) {
            this.name = name;
        }

        private void add(BigDecimal fee) {
            count++;
            if (fee != null) {
                total = total.add(fee);
            }
        }
    }
}
