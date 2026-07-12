package com.inventory.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;

import com.inventory.model.Product;
import com.inventory.service.MasterDataService;
import com.inventory.service.ProductService;
import com.inventory.util.ConfirmDialog;
import com.inventory.util.Formatters;
import com.inventory.util.JsonDataUtil;
import com.inventory.util.Session;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * UC02 Input Stok Barang, UC03 Input Validasi Pemasukan Barang (Try-Catch), dan
 * UC04 Cek Status Expired & Rusak (kolom status pada tabel).
 */
public class ProductsController implements Refreshable {

    @FXML
    private TextField searchField;
    @FXML
    private TableView<Product> productsTable;
    @FXML
    private TableColumn<Product, Integer> colId;
    @FXML
    private TableColumn<Product, String> colName;
    @FXML
    private TableColumn<Product, String> colCategory;
    @FXML
    private TableColumn<Product, String> colManufacturer;
    @FXML
    private TableColumn<Product, String> colPrice;
    @FXML
    private TableColumn<Product, Integer> colStock;
    @FXML
    private TableColumn<Product, String> colExpiry;
    @FXML
    private TableColumn<Product, String> colStatus;

    @FXML
    private TextField nameField;
    @FXML
    private TextField upcField;
    @FXML
    private TextField priceField;
    @FXML
    private TextField stockField;
    @FXML
    private ComboBox<String> categoryCombo;
    @FXML
    private ComboBox<String> manufacturerCombo;
    @FXML
    private DatePicker expiryPicker;
    @FXML
    private Label formMessage;

    private Product selected;

    /** Format tanggal input DIPAKSA dd-MM-yyyy, sama seperti yang ditampilkan
     * di kolom "Kadaluarsa" pada tabel (lihat Product.DISPLAY_FORMAT), supaya
     * tidak tergantung locale sistem (yang bisa membaca "9/7/2026" sebagai
     * 7 September, bukan 9 Juli, kalau locale-nya gaya Amerika). */
    private static final DateTimeFormatter EXPIRY_INPUT_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Formatters.localeId());

    @Override
    public void init() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colManufacturer.setCellValueFactory(new PropertyValueFactory<>("manufacturer"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("retailPriceDisplay"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("quantityInStock"));
        colExpiry.setCellValueFactory(new PropertyValueFactory<>("expiryDateDisplay"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("statusLabel"));

        expiryPicker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : EXPIRY_INPUT_FORMAT.format(date);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(s.trim(), EXPIRY_INPUT_FORMAT);
                } catch (Exception e) {
                    return null;
                }
            }
        });
        expiryPicker.setPromptText("dd-MM-yyyy");

        productsTable.setRowFactory(tv -> new TableRow<Product>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-near-expiry", "row-expired");
                if (item != null && !empty) {
                    if (item.isExpired()) {
                        getStyleClass().add("row-expired"); 
                    }else if (item.isNearExpiry()) {
                        getStyleClass().add("row-near-expiry");
                    }
                }
            }
        });

        productsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, chosen) -> {
            if (chosen != null) {
                populateForm(chosen);
            }
        });

        categoryCombo.setItems(FXCollections.observableArrayList(MasterDataService.getInstance().getCategories()));
        manufacturerCombo.setItems(FXCollections.observableArrayList(MasterDataService.getInstance().getManufacturers()));

        searchField.textProperty().addListener((obs, old, val) -> refreshTable(val));

        refreshTable("");
        handleClear();
    }

    private void refreshTable(String query) {
        List<Product> all = ProductService.getInstance().getAll();
        String q = query == null ? "" : query.trim().toLowerCase();
        ObservableList<Product> filtered = FXCollections.observableArrayList();
        for (Product p : all) {
            if (q.isEmpty()
                    || p.getProductName().toLowerCase().contains(q)
                    || p.getCategory().toLowerCase().contains(q)
                    || p.getManufacturer().toLowerCase().contains(q)) {
                filtered.add(p);
            }
        }
        productsTable.setItems(filtered);
    }

    private void populateForm(Product p) {
        selected = p;
        nameField.setText(p.getProductName());
        upcField.setText(p.getUpc());
        priceField.setText(String.valueOf((long) p.getRetailPrice()));
        stockField.setText(String.valueOf(p.getQuantityInStock()));
        categoryCombo.setValue(p.getCategory());
        manufacturerCombo.setValue(p.getManufacturer());
        expiryPicker.setValue(p.getExpiryDate());
        formMessage.setText("");
    }

    /**
     * UC03/R03.1: validasi tipe data numerik menggunakan Try-Catch.
     */
    private Double parsePriceOrAlert() {
        try {
            return Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            showNumberFormatAlert();
            return null;
        }
    }

    private Integer parseStockOrAlert() {
        try {
            return Integer.parseInt(stockField.getText().trim());
        } catch (NumberFormatException e) {
            showNumberFormatAlert();
            return null;
        }
    }

    /**
     * R03.2: sistem tidak boleh crash - anomali ditangkap lalu ditampilkan
     * sebagai pop-up.
     */
    private void showNumberFormatAlert() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Input Tidak Valid");
        alert.setHeaderText(null);
        alert.setContentText("Input jumlah/harga harus berupa angka!");
        alert.showAndWait();
    }

    private Stage currentStage() {
        return (Stage) productsTable.getScene().getWindow();
    }

    @FXML
    private void handleAdd() {
        String name = safe(nameField.getText());
        String upc = safe(upcField.getText());
        String category = categoryCombo.getValue();
        String manufacturer = manufacturerCombo.getValue();
        LocalDate expiry = expiryPicker.getValue();

        if (name.isEmpty() || category == null || manufacturer == null || expiry == null) {
            formMessage.setText("Lengkapi nama, kategori, pemasok, dan tanggal kadaluarsa.");
            return;
        }
        Double price = parsePriceOrAlert();
        if (price == null) {
            return;
        }
        Integer stock = parseStockOrAlert();
        if (stock == null) {
            return;
        }

        LinkedHashMap<String, String> ringkasan = new LinkedHashMap<>();
        ringkasan.put("Nama", name);
        ringkasan.put("Harga", Formatters.rupiah(price));
        ringkasan.put("Stok", String.valueOf(stock));
        ringkasan.put("Kadaluarsa", expiry.toString());

        boolean ok = ConfirmDialog.show(currentStage(), Session.getUsername(),
                "Simpan produk baru ini?", ringkasan);
        if (!ok) {
            return;
        }

        Product p = new Product(ProductService.getInstance().nextId(), upc, name, price, stock,
                manufacturer, category, expiry);
        ProductService.getInstance().addProduct(p);
        refreshTable(searchField.getText());
        handleClear();
        formMessage.setText("Produk baru berhasil disimpan.");
    }

    @FXML
    private void handleUpdate() {
        if (selected == null) {
            formMessage.setText("Pilih produk pada tabel terlebih dahulu untuk diubah.");
            return;
        }
        String name = safe(nameField.getText());
        String upc = safe(upcField.getText());
        String category = categoryCombo.getValue();
        String manufacturer = manufacturerCombo.getValue();
        LocalDate expiry = expiryPicker.getValue();

        if (name.isEmpty() || category == null || manufacturer == null || expiry == null) {
            formMessage.setText("Lengkapi nama, kategori, pemasok, dan tanggal kadaluarsa.");
            return;
        }
        Double price = parsePriceOrAlert();
        if (price == null) {
            return;
        }
        Integer stock = parseStockOrAlert();
        if (stock == null) {
            return;
        }

        boolean ok = ConfirmDialog.show(currentStage(), Session.getUsername(),
                "Simpan perubahan pada produk #" + selected.getId() + "?", new LinkedHashMap<>());
        if (!ok) {
            return;
        }

        Product edited = new Product(selected.getId(), upc, name, price, stock, manufacturer, category, expiry);
        ProductService.getInstance().updateProduct(edited);
        refreshTable(searchField.getText());
        handleClear();
        formMessage.setText("Perubahan produk berhasil disimpan.");
    }

    @FXML
    private void handleDelete() {
        if (selected == null) {
            formMessage.setText("Pilih produk pada tabel terlebih dahulu untuk dihapus.");
            return;
        }
        LinkedHashMap<String, String> ringkasan = new LinkedHashMap<>();
        ringkasan.put("Produk", selected.getProductName());
        boolean ok = ConfirmDialog.show(currentStage(), Session.getUsername(),
                "Hapus produk ini secara permanen?", ringkasan);
        if (!ok) {
            return;
        }

        ProductService.getInstance().deleteProduct(selected.getId());
        refreshTable(searchField.getText());
        handleClear();
        formMessage.setText("Produk berhasil dihapus.");
    }

    @FXML
    private void handleClear() {
        selected = null;
        productsTable.getSelectionModel().clearSelection();
        nameField.clear();
        upcField.clear();
        priceField.clear();
        stockField.clear();
        categoryCombo.setValue(null);
        manufacturerCombo.setValue(null);
        expiryPicker.setValue(null);
        formMessage.setText("");
    }

    private String safe(String s) {
        return JsonDataUtil.sanitize(s == null ? "" : s.trim());
    }
}
