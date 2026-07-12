package com.inventory.controller;

import com.inventory.service.MasterDataService;
import com.inventory.util.JsonDataUtil;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/**
 * Data master Pemasok dipakai untuk mengisi ComboBox pada form Produk.
 */
public class ManufacturersController implements Refreshable {

    @FXML
    private ListView<String> manufacturerList;
    @FXML
    private TextField nameField;
    @FXML
    private Label formMessage;

    @Override
    public void init() {
        refreshList();
        manufacturerList.getSelectionModel().selectedItemProperty().addListener((obs, old, chosen) -> {
            if (chosen != null) {
                nameField.setText(chosen);
            }
        });
    }

    private void refreshList() {
        manufacturerList.setItems(FXCollections.observableArrayList(MasterDataService.getInstance().getManufacturers()));
    }

    @FXML
    private void handleAdd() {
        String name = JsonDataUtil.sanitize(nameField.getText() == null ? "" : nameField.getText().trim());
        if (name.isEmpty()) {
            formMessage.setText("Nama pemasok tidak boleh kosong.");
            return;
        }
        boolean added = MasterDataService.getInstance().addManufacturer(name);
        if (!added) {
            formMessage.setText("Pemasok sudah ada.");
            return;
        }
        refreshList();
        nameField.clear();
        formMessage.setText("Pemasok ditambahkan.");
    }

    @FXML
    private void handleRename() {
        String selected = manufacturerList.getSelectionModel().getSelectedItem();
        String name = JsonDataUtil.sanitize(nameField.getText() == null ? "" : nameField.getText().trim());
        if (selected == null) {
            formMessage.setText("Pilih pemasok pada daftar terlebih dahulu.");
            return;
        }
        if (name.isEmpty()) {
            formMessage.setText("Nama baru tidak boleh kosong.");
            return;
        }
        MasterDataService.getInstance().renameManufacturer(selected, name);
        refreshList();
        formMessage.setText("Pemasok diubah.");
    }

    @FXML
    private void handleDelete() {
        String selected = manufacturerList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            formMessage.setText("Pilih pemasok pada daftar untuk dihapus.");
            return;
        }
        MasterDataService.getInstance().deleteManufacturer(selected);
        refreshList();
        nameField.clear();
        formMessage.setText("Pemasok dihapus.");
    }
}
