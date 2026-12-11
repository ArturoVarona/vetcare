package com.vetcare.ui;

import com.vetcare.domain.Owner;
import com.vetcare.service.OwnerService;
import com.vetcare.util.Inputs;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class OwnersController implements Refreshable {

    @FXML private TextField txtSearch;
    @FXML private TextField txtDocument;
    @FXML private TextField txtName;
    @FXML private TextField txtPhone;
    @FXML private TextField txtEmail;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private TableView<Owner> ownerTable;
    @FXML private TableColumn<Owner, String> colDocument;
    @FXML private TableColumn<Owner, String> colName;
    @FXML private TableColumn<Owner, String> colPhone;
    @FXML private TableColumn<Owner, String> colEmail;

    private final OwnerService ownerService;
    private final ObservableList<Owner> masterData = FXCollections.observableArrayList();
    private final FilteredList<Owner> filtered = new FilteredList<>(masterData, owner -> true);

    public OwnersController(OwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @FXML
    private void initialize() {
        colDocument.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDocumentId()));
        colName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getFullName()));
        colPhone.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPhone()));
        colEmail.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getEmail() == null ? "" : cell.getValue().getEmail()));

        SortedList<Owner> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(ownerTable.comparatorProperty());
        ownerTable.setItems(sorted);
        Tables.setUp(ownerTable, "No hay dueños para mostrar");

        txtSearch.textProperty().addListener((obs, oldText, text) -> {
            String needle = Inputs.normalize(text);
            filtered.setPredicate(owner -> needle.isEmpty()
                    || Inputs.contains(owner.getFullName(), needle)
                    || Inputs.contains(owner.getDocumentId(), needle)
                    || Inputs.contains(owner.getPhone(), needle));
        });

        ownerTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldOwner, owner) -> showInForm(owner));
        btnUpdate.disableProperty().bind(ownerTable.getSelectionModel().selectedItemProperty().isNull());
        btnDelete.disableProperty().bind(ownerTable.getSelectionModel().selectedItemProperty().isNull());

        refresh();
    }

    @Override
    public void refresh() {
        Alerts.run(() -> masterData.setAll(ownerService.findAll()));
    }

    @FXML
    private void onRegister() {
        Alerts.run(() -> {
            Owner owner = ownerService.register(txtDocument.getText(), txtName.getText(),
                    txtPhone.getText(), txtEmail.getText());
            Alerts.info("Dueño registrado: " + owner.getFullName());
            onClear();
            refresh();
        });
    }

    @FXML
    private void onUpdate() {
        Alerts.run(() -> {
            Owner selected = ownerTable.getSelectionModel().getSelectedItem();
            ownerService.update(selected.getId(), txtDocument.getText(), txtName.getText(),
                    txtPhone.getText(), txtEmail.getText());
            Alerts.info("Dueño actualizado");
            onClear();
            refresh();
        });
    }

    @FXML
    private void onDelete() {
        Alerts.run(() -> {
            Owner selected = ownerTable.getSelectionModel().getSelectedItem();
            if (!Alerts.confirm("¿Eliminar a " + selected.getFullName() + "?")) {
                return;
            }
            ownerService.delete(selected.getId());
            Alerts.info("Dueño eliminado");
            onClear();
            refresh();
        });
    }

    @FXML
    private void onClear() {
        ownerTable.getSelectionModel().clearSelection();
        showInForm(null);
    }

    private void showInForm(Owner owner) {
        txtDocument.setText(owner == null ? "" : owner.getDocumentId());
        txtName.setText(owner == null ? "" : owner.getFullName());
        txtPhone.setText(owner == null ? "" : owner.getPhone());
        txtEmail.setText(owner == null || owner.getEmail() == null ? "" : owner.getEmail());
    }
}
