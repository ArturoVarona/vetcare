package com.vetcare.ui;

import com.vetcare.domain.Appointment;
import com.vetcare.domain.AppointmentStatus;
import com.vetcare.domain.Pet;
import com.vetcare.exception.BusinessRule;
import com.vetcare.service.AppointmentService;
import com.vetcare.service.PetCatalog;
import com.vetcare.service.ServiceCatalog;
import com.vetcare.util.Dates;
import com.vetcare.util.Inputs;
import com.vetcare.util.Labels;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class AppointmentsController implements Refreshable {

    private static final String ALL_STATUSES = "Todos";
    private static final String EMPTY_VALUE = "—";
    private static final LocalTime FIRST_SLOT = LocalTime.of(8, 0);
    private static final LocalTime LAST_SLOT = LocalTime.of(17, 30);
    private static final int SLOT_MINUTES = 30;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private ComboBox<Pet> cmbPet;
    @FXML private ComboBox<com.vetcare.domain.Veterinarian> cmbVet;
    @FXML private DatePicker dpDate;
    @FXML private ComboBox<LocalTime> cmbTime;
    @FXML private TextField txtReason;
    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbStatusFilter;
    @FXML private Button btnAttend;
    @FXML private Button btnCancel;
    @FXML private TableView<Appointment> appointmentTable;
    @FXML private TableColumn<Appointment, String> colId;
    @FXML private TableColumn<Appointment, String> colPet;
    @FXML private TableColumn<Appointment, String> colWhen;
    @FXML private TableColumn<Appointment, String> colVet;
    @FXML private TableColumn<Appointment, String> colReason;
    @FXML private TableColumn<Appointment, String> colStatus;
    @FXML private TableColumn<Appointment, String> colFee;

    private final AppointmentService appointmentService;
    private final PetCatalog petCatalog;
    private final ServiceCatalog serviceCatalog;
    private final ObservableList<Appointment> masterData = FXCollections.observableArrayList();
    private final FilteredList<Appointment> filtered = new FilteredList<>(masterData, appointment -> true);
    private PetCatalog.Snapshot directory = PetCatalog.Snapshot.empty();

    public AppointmentsController(AppointmentService appointmentService, PetCatalog petCatalog, ServiceCatalog serviceCatalog) {
        this.appointmentService = appointmentService;
        this.petCatalog = petCatalog;
        this.serviceCatalog = serviceCatalog;
    }

    @FXML
    private void initialize() {
        setUpForm();
        setUpTable();
        setUpFilters();
        refresh();
    }

    @Override
    public void refresh() {
        Alerts.run(() -> {
            directory = petCatalog.load();

            cmbVet.getItems().setAll(
                    appointmentService.findVeterinarians());
            cmbPet.getItems().setAll(directory.pets());
            cmbPet.setValue(null);

            List<Appointment> appointments = new ArrayList<>(appointmentService.findAll());
            appointments.sort(Comparator.comparing(Appointment::getScheduledAt).reversed());
            masterData.setAll(appointments);
            appointmentTable.refresh();
        });
    }

    // ---- acciones de los botones -------------------------------------------------------------

    @FXML
    private void onSchedule() {
        Alerts.run(() -> {
            Pet pet = requirePet();
            long vetId = requireVetId();
            var when = readDateTime();

            var selection = ServiceSelectionDialog.show(
                    serviceCatalog, List.of(), true);

            if (selection.isEmpty()) {
                return;
            }

            Appointment appointment = appointmentService.schedule(
                    pet.getId(), vetId, when, txtReason.getText(), selection.get());
            Alerts.info("Cita agendada para " + Dates.format(appointment.getScheduledAt()));
            onClear();
            refresh();
        });
    }

    @FXML
    private void onAttendNow() {
        Alerts.run(() -> {
            Pet pet = requirePet();
            long vetId = requireVetId();
            var selection = ServiceSelectionDialog.show(serviceCatalog);

            if (selection.isEmpty()) {
                return;
            }

            Appointment appointment = appointmentService.registerAndCharge(
                    pet.getId(), vetId, txtReason.getText(), selection.get());
            Alerts.info("Atención registrada. Cobro: " + Labels.money(appointment.getFee()));
            onClear();
            refresh();
        });
    }

    @FXML
    private void onAttend() {
        Alerts.run(() -> {
            Appointment selected = appointmentTable.getSelectionModel().getSelectedItem();
            String label = directory.petLabel(selected.getPetId());
            if (!Alerts.confirm("¿Marcar la cita de " + label + " como atendida y cobrarla?")) {
                return;
            }
            var selection = ServiceSelectionDialog.show(serviceCatalog, appointmentService.findEstimate(selected.getId()), false);

            if (selection.isEmpty()) {
                return;
            }

            Appointment done = appointmentService.attend(
                    selected.getId(), selection.get());
            Alerts.info("Cita atendida. Cobro: " + Labels.money(done.getFee()));
            refresh();
        });
    }

    @FXML
    private void onCancel() {
        Alerts.run(() -> {
            Appointment selected = appointmentTable.getSelectionModel().getSelectedItem();
            String label = directory.petLabel(selected.getPetId());
            if (!Alerts.confirm("¿Cancelar la cita de " + label + "? El horario quedará libre.")) {
                return;
            }
            appointmentService.cancel(selected.getId());
            Alerts.info("Cita cancelada");
            refresh();
        });
    }

    @FXML
    private void onClear() {
        cmbPet.setValue(null);
        cmbVet.setValue(null);
        dpDate.setValue(null);
        cmbTime.setValue(null);
        txtReason.clear();
    }

    // ---- lectura del formulario --------------------------------------------------------------

    private Pet requirePet() {
        Pet pet = cmbPet.getValue();
        if (pet == null) {
            throw new BusinessRule("Seleccione la mascota");
        }
        return pet;
    }

    private long requireVetId() {

        var vet = cmbVet.getValue();

        if (vet == null) {
            throw new BusinessRule(
                    "Seleccione un veterinario");
        }

        return vet.id();
    }

    private OffsetDateTime readDateTime() {
        if (dpDate.getValue() == null) {
            throw new BusinessRule("Elija la fecha de la cita");
        }
        if (cmbTime.getValue() == null) {
            throw new BusinessRule("Elija la hora de la cita");
        }
        return Dates.toOffset(dpDate.getValue(), cmbTime.getValue());
    }

    // ---- configuración inicial de la pantalla ------------------------------------------------

    private void setUpForm() {
        cmbPet.setConverter(Converters.of(pet -> directory.petLabel(pet.getId())));

        cmbTime.setConverter(Converters.of(TIME_FORMAT::format));
        for (LocalTime slot = FIRST_SLOT; !slot.isAfter(LAST_SLOT); slot = slot.plusMinutes(SLOT_MINUTES)) {
            cmbTime.getItems().add(slot);
        }
    }

    private void setUpTable() {
        colId.setCellValueFactory(cell -> new ReadOnlyStringWrapper(String.valueOf(cell.getValue().getId())));
        colPet.setCellValueFactory(cell -> new ReadOnlyStringWrapper(directory.petLabel(cell.getValue().getPetId())));
        colWhen.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Dates.format(cell.getValue().getScheduledAt())));
        colVet.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cmbVet.getItems().stream()
                .filter(v -> v.id() == cell.getValue().getVetId())
                .map(v -> v.fullName())
                .findFirst()
                .orElse(String.valueOf(cell.getValue().getVetId()))));
        colReason.setCellValueFactory(cell -> new ReadOnlyStringWrapper(textOrEmpty(cell.getValue().getReason())));
        colStatus.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Labels.status(cell.getValue().getStatus())));
        colFee.setCellValueFactory(cell -> new ReadOnlyStringWrapper(feeText(cell.getValue())));
        colStatus.setCellFactory(column -> new StatusCell());

        SortedList<Appointment> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(appointmentTable.comparatorProperty());
        appointmentTable.setItems(sorted);
        Tables.setUp(appointmentTable, "No hay citas para mostrar");

        // solo una cita programada se puede atender o cancelar
        BooleanBinding noScheduledSelected = Bindings.createBooleanBinding(() -> {
            Appointment selected = appointmentTable.getSelectionModel().getSelectedItem();
            return selected == null || selected.getStatus() != AppointmentStatus.SCHEDULED;
        }, appointmentTable.getSelectionModel().selectedItemProperty());
        btnAttend.disableProperty().bind(noScheduledSelected);
        btnCancel.disableProperty().bind(noScheduledSelected);
    }

    private void setUpFilters() {
        cmbStatusFilter.getItems().add(ALL_STATUSES);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            cmbStatusFilter.getItems().add(Labels.status(status));
        }
        cmbStatusFilter.setValue(ALL_STATUSES);

        txtSearch.textProperty().addListener((obs, oldText, text) -> applyFilter());
        cmbStatusFilter.valueProperty().addListener((obs, oldValue, value) -> applyFilter());
    }

    private void applyFilter() {
        String needle = Inputs.normalize(txtSearch.getText());
        String status = cmbStatusFilter.getValue();
        filtered.setPredicate(appointment -> {
            boolean statusMatches = status == null || ALL_STATUSES.equals(status)
                    || status.equals(Labels.status(appointment.getStatus()));
            boolean textMatches = needle.isEmpty()
                    || Inputs.contains(directory.petLabel(appointment.getPetId()), needle)
                    || Inputs.contains(appointment.getReason(), needle);
            return statusMatches && textMatches;
        });
    }

    private String feeText(Appointment appointment) {
        return appointment.getStatus() == AppointmentStatus.DONE ? Labels.money(appointment.getFee()) : EMPTY_VALUE;
    }

    private String textOrEmpty(String text) {
        return text == null ? "" : text;
    }

    /** Muestra el estado de la cita como una etiqueta de color (Programada, Atendida, Cancelada). */
    private static final class StatusCell extends TableCell<Appointment, String> {

        private final Label chip = new Label();

        @Override
        protected void updateItem(String statusText, boolean empty) {
            super.updateItem(statusText, empty);
            if (empty || statusText == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            chip.setText(statusText);
            chip.getStyleClass().setAll("status-chip", styleClassFor(statusText));
            setText(null);
            setGraphic(chip);
        }

        // Se deduce del texto mostrado para no depender de qué fila tiene la celda en este instante
        private static String styleClassFor(String statusText) {
            if (statusText.equals(Labels.status(AppointmentStatus.DONE))) {
                return "status-done";
            }
            if (statusText.equals(Labels.status(AppointmentStatus.CANCELLED))) {
                return "status-cancelled";
            }
            return "status-scheduled";
        }
    }
}
