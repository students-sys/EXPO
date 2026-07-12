package com.inventory;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Entry point aplikasi desktop SIBUK (Sistem Pembukuan) untuk Hazel Frozen
 * Food. Sesuai SRS 2.1: sistem berdiri sendiri berbasis JavaFX (desktop,
 * luring/offline).
 */
public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("login.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1000, 620);
        stage.setTitle("SIBUK - Sistem Pembukuan | Hazel Frozen Food");
        stage.setMinWidth(860);
        stage.setMinHeight(560);
        try {
            stage.getIcons().add(new Image(App.class.getResourceAsStream("img/hazel_logo.png")));
        } catch (Exception ignored) {
            // ikon opsional; aplikasi tetap berjalan bila gagal dimuat
        }
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
