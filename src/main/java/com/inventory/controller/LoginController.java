package com.inventory.controller;

import com.inventory.model.User;
import com.inventory.service.UserService;
import com.inventory.util.Session;

import java.io.IOException;
import java.util.Optional;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * UC01 Otentikasi Login. R01.1: menyediakan formulir login untuk verifikasi
 * identitas. R01.2: membedakan hak akses Staff/Owner dan mengarahkan ke
 * Dashboard yang sesuai.
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Username dan password tidak boleh kosong.");
            return;
        }

        Optional<User> found = UserService.getInstance().authenticate(username, password);
        if (found.isEmpty()) {
            errorLabel.setText("Username atau password salah.");
            passwordField.clear();
            return;
        }

        Session.login(found.get());

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/inventory/main.fxml"));
            Parent root = loader.load();
            MainController controller = loader.getController();
            controller.init();

            // Ambil Stage lewat salah satu node yang selalu ada di scene ini,
            // supaya tetap benar walau aksi dipicu dari Enter di passwordField (bukan tombol).
            Stage stage = (Stage) usernameField.getScene().getWindow();
            Scene scene = new Scene(root, 1300, 820);
            stage.setScene(scene);
            stage.setMinWidth(1024);
            stage.setMinHeight(680);
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
            errorLabel.setText("Gagal memuat halaman utama.");
        }
    }
}
