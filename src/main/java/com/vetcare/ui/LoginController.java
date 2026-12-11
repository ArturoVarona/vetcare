package com.vetcare.ui;

import com.vetcare.domain.User;
import com.vetcare.exception.AuthenticationException;
import com.vetcare.exception.BusinessRule;
import com.vetcare.exception.DataAccessException;
import com.vetcare.service.AuthService;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;

    private final AuthService authService;
    private final Consumer<User> onLoginSuccess;   // quien sabe abrir el menú principal

    public LoginController(AuthService authService, Consumer<User> onLoginSuccess) {
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;
    }

    @FXML
    private void onLogin() {
        lblError.setText("");
        User user;
        try {
            user = authService.login(txtUsername.getText(), txtPassword.getText());
        } catch (AuthenticationException | BusinessRule e) {
            lblError.setText(e.getMessage());
            return;
        } catch (DataAccessException e) {
            lblError.setText("No hay conexión con la base de datos. Intente de nuevo.");
            return;
        } catch (RuntimeException e) {
            lblError.setText("Ocurrió un error inesperado. Intente de nuevo.");
            return;
        }
        onLoginSuccess.accept(user);   // fuera del try: un fallo al abrir el menú no se disfraza de error de login
    }
}
