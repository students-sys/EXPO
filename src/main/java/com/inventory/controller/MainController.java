package com.inventory.controller;

import com.inventory.util.Session;

import java.io.IOException;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Kerangka utama (shell) aplikasi: sidebar navigasi + area konten yang
 * berganti-ganti (StackPane). R01.2 / SR02: tombol "Laporan Keuangan"
 * disembunyikan untuk peran Staff karena eksklusif untuk Owner.
 */
public class MainController {

    @FXML private StackPane contentArea;
    @FXML private Label userLabel;

    @FXML private Button btnHome;
    @FXML private Button btnProducts;
    @FXML private Button btnCategories;
    @FXML private Button btnManufacturers;
    @FXML private Button btnTransactions;
    @FXML private Button btnDefects;
    @FXML private Button btnReport;
    @FXML private Button btnSignOut;

    private Button[] navButtons;

    public void init() {
        navButtons = new Button[]{btnHome, btnProducts, btnCategories, btnManufacturers,
                btnTransactions, btnDefects, btnReport};

        Navigator.register(this);

        userLabel.setText("User: " + Session.getUsername() + "  (" + Session.getRole().getLabel() + ")");

        // SR02: akses laporan finansial & grafik keuntungan hanya untuk Owner.
        boolean owner = Session.isOwner();
        btnReport.setVisible(owner);
        btnReport.setManaged(owner);

        showHome();
    }

    @FXML
    void showHome() {
        load("home", btnHome);
    }

    @FXML
    void showProducts() {
        load("products", btnProducts);
    }

    @FXML
    void showCategories() {
        load("categories", btnCategories);
    }

    @FXML
    void showManufacturers() {
        load("manufacturers", btnManufacturers);
    }

    @FXML
    void showTransactions() {
        load("transactions", btnTransactions);
    }

    @FXML
    void showDefects() {
        load("defects", btnDefects);
    }

    @FXML
    void showReport() {
        if (!Session.isOwner()) {
            return; // SR02: pertahanan tambahan selain menyembunyikan tombol
        }
        load("report", btnReport);
    }

    @FXML
    private void signOut(ActionEvent event) {
        Session.logout();
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/com/inventory/login.fxml"));
            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.setScene(new Scene(root, 480, 600));
            stage.setMinWidth(0);
            stage.setMinHeight(0);
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void load(String fxml, Button activeButton) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/inventory/" + fxml + ".fxml"));
            Node view = loader.load();

            Object controller = loader.getController();
            if (controller instanceof Refreshable refreshable) {
                refreshable.init();
            }

            contentArea.getChildren().setAll(view);
            highlight(activeButton);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void highlight(Button active) {
        for (Button b : navButtons) {
            if (b == null) continue;
            b.getStyleClass().setAll(b == active ? "nav-button-active" : "nav-button");
        }
    }
}
