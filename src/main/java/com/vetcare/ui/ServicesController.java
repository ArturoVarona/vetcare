package com.vetcare.ui;

import java.math.BigDecimal;

import com.vetcare.domain.VeterinaryService;
import com.vetcare.exception.BusinessRule;
import com.vetcare.service.ServiceCatalog;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class ServicesController implements Refreshable {
    
    @FXML private VBox adminPanel;
    @FXML private TextField txtName;
    @FXML private TextField txtPrice;
    @FXML private TextArea txtDescription;
    @FXML private CheckBox chkActive;

    @FXML private TableView<VeterinaryService> serviceTable;
    @FXML private TableColumn<VeterinaryService, String> colId;
    @FXML private TableColumn<VeterinaryService, String> colName;
    @FXML private TableColumn<VeterinaryService, String> colDescription;
    @FXML private TableColumn<VeterinaryService, String> colPrice;
    @FXML private TableColumn<VeterinaryService, String> colActive;

    private final ServiceCatalog catalog;
    private final boolean canEdit;

    public ServicesController(ServiceCatalog catalog, boolean canEdit) {
        this.catalog = catalog;
        this.canEdit = canEdit;
    }

    @FXML
    private void initialize() {
        
        adminPanel.setVisible(canEdit);
        adminPanel.setManaged(canEdit);

        
        txtName.setEditable(canEdit);
        txtPrice.setEditable(canEdit);
        txtDescription.setEditable(canEdit);
        chkActive.setDisable(!canEdit);

        colId.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        String.valueOf(cell.getValue().getId())));

        colName.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().getName()));

        colDescription.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().getDescription()));

        colPrice.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        "$" + cell.getValue().getPrice().toPlainString()));

        colActive.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().isActive()
                                ? "Activo" : "Inactivo"));

        serviceTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, previous, selected) -> {
                    if (selected != null) {
                        loadService(selected);
                    }
                });

        chkActive.setSelected(true);

        refresh();
    }

    @Override
    public void refresh() {
        Alerts.run(() -> {
            serviceTable.setItems(
                    FXCollections.observableArrayList(
                            catalog.findAll()));
        });
    }

    @FXML
    private void onSave() {

        if (!canEdit) {
            Alerts.error("Solo el administrador puede modificar los servicios");
            return;
        }
        Alerts.run(() -> {

            catalog.register(
                    txtName.getText(),
                    txtDescription.getText(),
                    readPrice());

            Alerts.info("Servicio registrado correctamente");

            onClear();
            refresh();
        });
    }

    @FXML
    private void onUpdate() {

        if (!canEdit) {
            Alerts.error("Solo el administrador puede modificar los servicios");
            return;
        }
        Alerts.run(() -> {

            VeterinaryService selected = requireSelection();

            catalog.update(
                    selected.getId(),
                    txtName.getText(),
                    txtDescription.getText(),
                    readPrice(),
                    chkActive.isSelected());

            Alerts.info("Servicio actualizado correctamente");

            onClear();
            refresh();
        });
    }

    @FXML
    private void onDeactivate() {

        if (!canEdit) {
            Alerts.error("Solo el administrador puede modificar los servicios");
            return;
        }
        Alerts.run(() -> {

            VeterinaryService selected = requireSelection();

            if (!Alerts.confirm("Desea desactivar este servicio?")) {
                return;
            }

            catalog.deactivate(selected.getId());

            Alerts.info("Servicio desactivado");

            onClear();
            refresh();
        });
    }

    @FXML
    private void onActivate() {

        if (!canEdit) {
            Alerts.error("Solo el administrador puede modificar los servicios");
            return;
        }
        Alerts.run(() -> {

            VeterinaryService selected = requireSelection();

            catalog.activate(selected.getId());

            Alerts.info("Servicio activado");

            onClear();
            refresh();
        });
    }

    @FXML
    private void onClear() {

        serviceTable.getSelectionModel().clearSelection();

        txtName.clear();
        txtPrice.clear();
        txtDescription.clear();

        chkActive.setSelected(true);
    }

    private void loadService(VeterinaryService service) {

        txtName.setText(service.getName());

        txtPrice.setText(
                service.getPrice().toPlainString());

        txtDescription.setText(
                service.getDescription());

        chkActive.setSelected(service.isActive());
    }

    private VeterinaryService requireSelection() {

        VeterinaryService selected =
                serviceTable.getSelectionModel()
                        .getSelectedItem();

        if (selected == null) {
            throw new BusinessRule(
                    "Seleccione un servicio de la tabla");
        }

        return selected;
    }

    private BigDecimal readPrice() {

        String value = txtPrice.getText().trim();

        if (value.isEmpty()) {
            throw new BusinessRule(
                    "Ingrese el precio del servicio");
        }

        if (!value.matches("[0-9]+([.,][0-9]{1,2})?")) {
            throw new BusinessRule(
                    "Ingrese un precio valido. Ejemplo: 25.00");
        }

        return new BigDecimal(value.replace(',', '.'));
    }
}