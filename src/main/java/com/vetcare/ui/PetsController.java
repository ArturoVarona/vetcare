package com.vetcare.ui;

import com.vetcare.domain.Owner;
import com.vetcare.domain.Pet;
import com.vetcare.domain.Species;
import com.vetcare.exception.BusinessRule;
import com.vetcare.service.PetCatalog;
import com.vetcare.service.PetService;
import com.vetcare.util.Dates;
import com.vetcare.util.Inputs;
import com.vetcare.util.Labels;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class PetsController implements Refreshable {

    @FXML private TextField txtSearch;
    @FXML private ComboBox<Owner> cmbOwner;
    @FXML private TextField txtName;
    @FXML private ComboBox<Species> cmbSpecies;
    @FXML private TextField txtBreed;
    @FXML private DatePicker dpBirth;
    @FXML private Button btnUpdate;
    @FXML private Button btnDelete;
    @FXML private TableView<Pet> petTable;
    @FXML private TableColumn<Pet, String> colName;
    @FXML private TableColumn<Pet, String> colSpecies;
    @FXML private TableColumn<Pet, String> colBreed;
    @FXML private TableColumn<Pet, String> colBirth;
    @FXML private TableColumn<Pet, String> colOwner;

    private final PetService petService;
    private final PetCatalog petCatalog;
    private final ObservableList<Pet> masterData = FXCollections.observableArrayList();
    private final FilteredList<Pet> filtered = new FilteredList<>(masterData, pet -> true);
    private PetCatalog.Snapshot directory = PetCatalog.Snapshot.empty();

    public PetsController(PetService petService, PetCatalog petCatalog) {
        this.petService = petService;
        this.petCatalog = petCatalog;
    }

    @FXML
    private void initialize() {
        cmbOwner.setConverter(Converters.of(owner -> owner.getFullName() + " (" + owner.getDocumentId() + ")"));
        cmbSpecies.setConverter(Converters.of(Labels::species));
        cmbSpecies.getItems().setAll(Species.values());

        colName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getName()));
        colSpecies.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Labels.species(cell.getValue().getSpecies())));
        colBreed.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().getBreed() == null ? "" : cell.getValue().getBreed()));
        colBirth.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Dates.format(cell.getValue().getBirthDate())));
        colOwner.setCellValueFactory(cell -> new ReadOnlyStringWrapper(directory.ownerName(cell.getValue().getOwnerId())));

        SortedList<Pet> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(petTable.comparatorProperty());
        petTable.setItems(sorted);
        Tables.setUp(petTable, "No hay mascotas para mostrar");

        txtSearch.textProperty().addListener((obs, oldText, text) -> {
            String needle = Inputs.normalize(text);
            filtered.setPredicate(pet -> needle.isEmpty()
                    || Inputs.contains(pet.getName(), needle)
                    || Inputs.contains(pet.getBreed(), needle)
                    || Inputs.contains(directory.ownerName(pet.getOwnerId()), needle));
        });

        petTable.getSelectionModel().selectedItemProperty().addListener((obs, oldPet, pet) -> showInForm(pet));
        btnUpdate.disableProperty().bind(petTable.getSelectionModel().selectedItemProperty().isNull());
        btnDelete.disableProperty().bind(petTable.getSelectionModel().selectedItemProperty().isNull());

        refresh();
    }

    @Override
    public void refresh() {
        Alerts.run(() -> {
            directory = petCatalog.load();
            cmbOwner.getItems().setAll(directory.owners());
            masterData.setAll(directory.pets());
            petTable.refresh();
        });
    }

    @FXML
    private void onRegister() {
        Alerts.run(() -> {
            Owner owner = requireOwner();
            Pet pet = petService.register(owner.getId(), txtName.getText().trim(), cmbSpecies.getValue(),
                    Inputs.blankToNull(txtBreed.getText()), dpBirth.getValue());
            Alerts.info("Mascota registrada: " + pet.getName());
            onClear();
            refresh();
        });
    }

    @FXML
    private void onUpdate() {
        Alerts.run(() -> {
            Pet selected = petTable.getSelectionModel().getSelectedItem();
            Owner owner = requireOwner();
            petService.update(new Pet(selected.getId(), owner.getId(), txtName.getText().trim(),
                    cmbSpecies.getValue(), Inputs.blankToNull(txtBreed.getText()), dpBirth.getValue()));
            Alerts.info("Mascota actualizada");
            onClear();
            refresh();
        });
    }

    @FXML
    private void onDelete() {
        Alerts.run(() -> {
            Pet selected = petTable.getSelectionModel().getSelectedItem();
            if (!Alerts.confirm("¿Eliminar a " + selected.getName() + "?")) {
                return;
            }
            petService.delete(selected.getId());
            Alerts.info("Mascota eliminada");
            onClear();
            refresh();
        });
    }

    @FXML
    private void onClear() {
        petTable.getSelectionModel().clearSelection();
        showInForm(null);
    }

    private Owner requireOwner() {
        Owner owner = cmbOwner.getValue();
        if (owner == null) {
            throw new BusinessRule("Seleccione el dueño de la mascota");
        }
        return owner;
    }

    private void showInForm(Pet pet) {
        cmbOwner.setValue(pet == null ? null : directory.ownerById(pet.getOwnerId()));
        txtName.setText(pet == null ? "" : pet.getName());
        cmbSpecies.setValue(pet == null ? null : pet.getSpecies());
        txtBreed.setText(pet == null || pet.getBreed() == null ? "" : pet.getBreed());
        dpBirth.setValue(pet == null ? null : pet.getBirthDate());
    }
}
