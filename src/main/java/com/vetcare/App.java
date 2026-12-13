
package com.vetcare;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.vetcare.config.DatabaseConnection;
import com.vetcare.domain.User;
import com.vetcare.repository.AppointmentRepository;
import com.vetcare.repository.OwnerRepository;
import com.vetcare.repository.PetRepository;
import com.vetcare.repository.UserRepository;
import com.vetcare.repository.jdbc.JdbcAppointmentRepository;
import com.vetcare.repository.jdbc.JdbcOwnerRepository;
import com.vetcare.repository.jdbc.JdbcPetRepository;
import com.vetcare.repository.jdbc.JdbcUserRepository;
import com.vetcare.service.AppServices;
import com.vetcare.service.ServiceCatalog;
import com.vetcare.repository.jdbc.JdbcServiceRepository;
import com.vetcare.service.AppointmentService;
import com.vetcare.service.AuthService;
import com.vetcare.service.OwnerService;
import com.vetcare.service.PetCatalog;
import com.vetcare.service.PetService;
import com.vetcare.service.ReportService;
import com.vetcare.service.SupabaseAuthService;
import com.vetcare.strategy.StandardFeeStrategy;
import com.vetcare.ui.Alerts;
import com.vetcare.ui.LoginController;
import com.vetcare.ui.MainController;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private static final Logger LOGGER =
            Logger.getLogger(App.class.getName());

    private static final double MAIN_WIDTH = 1100;
    private static final BigDecimal STANDARD_FEE =
            new BigDecimal("25.00");
    private static final double MAIN_HEIGHT = 700;

    private Stage stage;
    private AuthService authService;
    private AppServices services;
    private DatabaseConnection db;

    @Override
    public void start(Stage stage) {
        this.stage = stage;

        try {
            db = DatabaseConnection.getInstance();

        } catch (SQLException | RuntimeException e) {

            if (e instanceof SQLException sqlException) {
                LOGGER.log(Level.SEVERE,
                        "No se pudo abrir la conexión. SQLState: {0}",
                        sqlException.getSQLState());
            } else {
                LOGGER.log(Level.SEVERE,
                        "Error al inicializar la conexión: {0}",
                        e.getClass().getSimpleName());
            }

            Alerts.error("No hay conexión con la base de datos.\n"
                    + "Revisa tu internet y los datos del archivo .env.");

            Platform.exit();
            return;
        }

        OwnerRepository ownerRepository =
                new JdbcOwnerRepository(db);

        PetRepository petRepository =
                new JdbcPetRepository(db);

        AppointmentRepository appointmentRepository =
                new JdbcAppointmentRepository(db);

        UserRepository userRepository =
                new JdbcUserRepository(db);

        OwnerService ownerService =
                new OwnerService(ownerRepository, petRepository);

        PetService petService =
                new PetService(petRepository, ownerRepository);

        AppointmentService appointmentService = new AppointmentService(
                appointmentRepository,
                petRepository,
                new StandardFeeStrategy(STANDARD_FEE),
                db);

        PetCatalog petCatalog =
                new PetCatalog(ownerService, petService);

        authService = new AuthService(
                new SupabaseAuthService(), userRepository);

        ServiceCatalog serviceCatalog = new ServiceCatalog(new JdbcServiceRepository(db));

        services = new AppServices(
                ownerService,
                petService,
                appointmentService,
                petCatalog,
                new ReportService(appointmentService, petCatalog),
                serviceCatalog);

        showLogin();
        stage.show();
    }

    private void showLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/view/login.fxml"));

            loader.setControllerFactory(
                    type -> new LoginController(authService, this::showMain));

            stage.setScene(new Scene(loader.load()));
            stage.setTitle("VetCare · Iniciar sesión");
            stage.centerOnScreen();

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "No se pudo cargar la pantalla de inicio de sesión", e);
        }
    }

    private void showMain(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/view/main.fxml"));

            loader.setController(
                    new MainController(user, services, this::showLogin));

            stage.setScene(
                    new Scene(loader.load(), MAIN_WIDTH, MAIN_HEIGHT));

            stage.setTitle("VetCare · " + user.getFullName());
            stage.centerOnScreen();

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "No se pudo cargar el menú principal", e);
        }
    }

    @Override
    public void stop() {
        if (db != null) {
            try {
                db.close();

                LOGGER.info(
                        "Conexión con la base de datos cerrada correctamente");

            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE,
                        "Error al cerrar la conexión. SQLState: {0}",
                        e.getSQLState());
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
