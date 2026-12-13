
package com.vetcare.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;

import com.vetcare.domain.Permission;
import com.vetcare.domain.Role;
import com.vetcare.domain.User;
import com.vetcare.service.AppServices;
import com.vetcare.util.Labels;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/** Menú principal: arma las pestañas que el rol del usuario puede ver. */
public class MainController {

    private static final Set<Role> EVERYONE =
            Set.of(Role.ADMIN, Role.VET, Role.RECEPTIONIST);

    private static final Set<Role> FRONT_DESK =
            Set.of(Role.ADMIN, Role.RECEPTIONIST);

    @FXML private Label lblUser;
    @FXML private TabPane tabPane;

    private final User user;
    private final AppServices services;
    private final Runnable onLogout;

    public MainController(User user, AppServices services, Runnable onLogout) {
        this.user = user;
        this.services = services;
        this.onLogout = onLogout;
    }

    @FXML
    private void initialize() {

        lblUser.setText(
                user.getFullName() + " · " + Labels.role(user.getRole()));

        addTab("Citas", "/view/appointments.fxml",
                new AppointmentsController(
                        services.appointments(),
                        services.catalog(),
                        services.serviceCatalog()),
                EVERYONE);

        addTab("Mascotas", "/view/pets.fxml",
                new PetsController(
                        services.pets(),
                        services.catalog()),
                EVERYONE);

        addTab("Dueños", "/view/owners.fxml",
                new OwnersController(services.owners()),
                FRONT_DESK);

        addTab("Servicios", "/view/services.fxml",
                new ServicesController(
                        services.serviceCatalog(),
                        user.hasPermission(Permission.MANAGE_SERVICES)),
                EVERYONE);

        addTab("Reportes", "/view/reports.fxml",
                new ReportsController(services.reports()),
                FRONT_DESK);
    }

    @FXML
    private void onLogout() {
        onLogout.run();
    }

    private void addTab(String title, String fxml,
                        Object controller, Set<Role> allowedRoles) {

        if (!allowedRoles.contains(user.getRole())) {
            return;
        }

        try {

            FXMLLoader loader =
                    new FXMLLoader(getClass().getResource(fxml));

            loader.setController(controller);

            Tab tab = new Tab(title, loader.load());
            tab.setClosable(false);

            if (controller instanceof Refreshable screen) {

                // Actualizar los datos al seleccionar la pestaña.
                tab.setOnSelectionChanged(event -> {
                    if (tab.isSelected()) {
                        screen.refresh();
                    }
                });
            }

            tabPane.getTabs().add(tab);

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "No se pudo cargar la pantalla " + title, e);
        }
    }
}
