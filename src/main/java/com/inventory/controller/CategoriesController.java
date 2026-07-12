package com.inventory.controller;

import com.inventory.service.MasterDataService;
import com.inventory.util.JsonDataUtil;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/**
 * Data master Kategori dipakai untuk mengisi ComboBox pada form Produk. Bukan
 * bagian dari UC01-UC08 secara eksplisit, namun mendukung UC02.
 */
public class CategoriesController implements Refreshable {

    @FXML
    private ListView<String> categoryList;
    @FXML
    private TextField nameField;
    @FXML
    private Label formMessage;

    @Override
    public void init() {
        refreshList();
        categoryList.getSelectionModel().selectedItemProperty().addListener((obs, old, chosen) -> {
            if (chosen != null) {
                nameField.setText(chosen);
            }
        });
    }

    private void refreshList() {
        categoryList.setItems(FXCollections.observableArrayList(MasterDataService.getInstance().getCategories()));
    }

    @FXML
    private void handleAdd() {
        String name = JsonDataUtil.sanitize(nameField.getText() == null ? "" : nameField.getText().trim());
        if (name.isEmpty()) {
            formMessage.setText("Nama kategori tidak boleh kosong.");
            return;
        }
        boolean added = MasterDataService.getInstance().addCategory(name);
        if (!added) {
            formMessage.setText("Kategori sudah ada.");
            return;
        }
        refreshList();
        nameField.clear();
        formMessage.setText("Kategori ditambahkan.");
    }

    @FXML
    private void handleRename() {
        String selected = categoryList.getSelectionModel().getSelectedItem();
        String name = JsonDataUtil.sanitize(nameField.getText() == null ? "" : nameField.getText().trim());
        if (selected == null) {
            formMessage.setText("Pilih kategori pada daftar terlebih dahulu.");
            return;
        }
        if (name.isEmpty()) {
            formMessage.setText("Nama baru tidak boleh kosong.");
            return;
        }
        MasterDataService.getInstance().renameCategory(selected, name);
        refreshList();
        formMessage.setText("Kategori diubah.");
    }

    @FXML
    private void handleDelete() {
        String selected = categoryList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            formMessage.setText("Pilih kategori pada daftar untuk dihapus.");
            return;
        }
        MasterDataService.getInstance().deleteCategory(selected);
        refreshList();
        nameField.clear();
        formMessage.setText("Kategori dihapus.");
    }
}
