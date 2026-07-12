package com.inventory.util;

import java.util.LinkedHashMap;
import java.util.Map;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Jendela popup konfirmasi (Ya/Tidak) yang menampilkan ringkasan data
 * sebelum aksi penting (simpan/hapus) dijalankan.
 */
public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    /**
     * @param owner    stage induk (jendela utama), untuk modality
     * @param username user yang sedang login, ditampilkan di pojok kiri bawah
     * @param question kalimat pertanyaan konfirmasi
     * @param fields   pasangan label -> nilai yang ditampilkan (urutan dipertahankan)
     * @return true jika user menekan "Ya", false jika "Tidak" / menutup jendela
     */
    public static boolean show(Stage owner, String username, String question,
                                LinkedHashMap<String, String> fields) {

        final boolean[] resultHolder = {false};

        Stage dialog = new Stage(StageStyle.UNDECORATED);
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);

        Label icon = new Label("\uD83E\uDDCA"); // emoji es batu (frozen food)
        icon.setStyle("-fx-font-size: 60px;");
        Label userLabel = new Label("User: " + username);
        userLabel.setStyle("-fx-text-fill: #8a7a55; -fx-font-size: 11px;");

        VBox leftPanel = new VBox(icon);
        leftPanel.setAlignment(Pos.CENTER);
        leftPanel.setPrefWidth(160);
        leftPanel.setStyle("-fx-background-color: #fdf3e0;");
        VBox.setVgrow(icon, Priority.ALWAYS);

        VBox leftWrapper = new VBox(leftPanel, userLabel);
        leftWrapper.setStyle("-fx-background-color: #fdf3e0;");
        leftWrapper.setPadding(new Insets(0, 0, 8, 12));
        VBox.setVgrow(leftPanel, Priority.ALWAYS);

        Label header = new Label(question);
        header.setWrapText(true);
        header.setFont(Font.font("System", FontWeight.BOLD, 20));
        header.setStyle("-fx-text-fill: #b5502e;");
        header.setMaxWidth(480);

        GridPane grid = new GridPane();
        grid.setHgap(30);
        grid.setVgap(10);
        int row = 0;
        for (Map.Entry<String, String> e : fields.entrySet()) {
            Label k = new Label(e.getKey());
            k.setStyle("-fx-text-fill: #555;");
            Label v = new Label(e.getValue());
            v.setFont(Font.font("System", FontWeight.BOLD, 14));
            v.setStyle("-fx-text-fill: #b5502e;");
            GridPane.setConstraints(k, 0, row);
            GridPane.setConstraints(v, 1, row);
            grid.getChildren().addAll(k, v);
            row++;
        }

        Button yesBtn = new Button("Ya");
        Button noBtn = new Button("Tidak");
        yesBtn.setPrefWidth(80);
        noBtn.setPrefWidth(80);
        yesBtn.setStyle("-fx-background-color: #f3d189;");

        yesBtn.setOnAction(e -> { resultHolder[0] = true; dialog.close(); });
        noBtn.setOnAction(e -> { resultHolder[0] = false; dialog.close(); });

        HBox buttons = new HBox(15, noBtn, yesBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox content = new VBox(25, header, grid, buttons);
        content.setPadding(new Insets(30));
        content.setAlignment(Pos.TOP_LEFT);
        VBox.setVgrow(grid, Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setLeft(leftWrapper);
        root.setCenter(content);
        root.setStyle("-fx-background-color: white; -fx-border-color: #ccc;");

        Scene scene = new Scene(root, 620, 380);
        dialog.setScene(scene);
        dialog.showAndWait();

        return resultHolder[0];
    }
}
