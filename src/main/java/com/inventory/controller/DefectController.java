package com.inventory.controller;

import com.inventory.model.DefectLog;
import com.inventory.model.Product;
import com.inventory.service.DefectService;
import com.inventory.service.ProductService;
import com.inventory.util.ConfirmDialog;
import com.inventory.util.JsonDataUtil;
import com.inventory.util.Formatters;
import com.inventory.util.Session;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * UC06 Pencatatan Barang Rusak (SDD 3.3): pilih barang -> input jumlah rusak ->
 * input keterangan &amp; tanggal -> validasi -> simpan ke log kerugian ->
 * kurangi stok inventaris -> tampilkan pesan berhasil.
 */
public class DefectController implements Refreshable {

    @FXML
    private TableView<DefectLog> defectsTable;
    @FXML
    private TableColumn<DefectLog, Integer> colId;
    @FXML
    private TableColumn<DefectLog, String> colProduct;
    @FXML
    private TableColumn<DefectLog, Integer> colQty;
    @FXML
    private TableColumn<DefectLog, String> colLoss;
    @FXML
    private TableColumn<DefectLog, String> colNote;
    @FXML
    private TableColumn<DefectLog, String> colDate;

    @FXML
    private TextField productSearchField;
    @FXML
    private ListView<Product> productSuggestionList;
    @FXML
    private Label selectedProductLabel;
    @FXML
    private TextField qtyField;
    @FXML
    private TextField noteField;
    @FXML
    private DatePicker datePicker;
    @FXML
    private Label formMessage;

    private Product selectedProduct;

    private static final DateTimeFormatter DATE_INPUT_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Formatters.localeId());

    @Override
    public void init() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colLoss.setCellValueFactory(new PropertyValueFactory<>("nilaiKerugianDisplay"));
        colNote.setCellValueFactory(new PropertyValueFactory<>("keterangan"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("tanggalDisplay"));

        datePicker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_INPUT_FORMAT.format(date);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(s.trim(), DATE_INPUT_FORMAT);
                } catch (Exception e) {
                    return null;
                }
            }
        });
        datePicker.setPromptText("dd-MM-yyyy");

        productSuggestionList.setCellFactory(list -> new ListCell<Product>() {
            @Override
            protected void updateItem(Product p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setText(null);
                } else {
                    String upc = p.getUpc() == null || p.getUpc().isBlank() ? "-" : p.getUpc();
                    setText(p.getProductName() + "   |  UPC: " + upc + "  |  Stok: " + p.getQuantityInStock());
                }
            }
        });

        // Sama seperti pola pencarian di Transaksi: ketik nama ATAU kode UPC,
        // daftar saran muncul otomatis di bawah field.
        productSearchField.textProperty().addListener((obs, old, val) -> {
            if (selectedProduct != null && val != null && val.equals(selectedProduct.getProductName())) {
                hideSuggestions();
                return;
            }
            showSuggestions(val);
        });

        productSuggestionList.setOnMouseClicked(e -> {
            Product chosen = productSuggestionList.getSelectionModel().getSelectedItem();
            if (chosen != null) {
                selectProduct(chosen);
            }
        });

        datePicker.setValue(LocalDate.now());
        refreshTable();
    }

    /** Menampilkan daftar produk yang cocok dengan nama ATAU kode UPC yang diketik. */
    private void showSuggestions(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        if (q.isEmpty()) {
            hideSuggestions();
            return;
        }
        List<Product> matches = ProductService.getInstance().getAll().stream()
                .filter(p -> p.getProductName().toLowerCase().contains(q)
                        || (p.getUpc() != null && p.getUpc().toLowerCase().contains(q)))
                .limit(20)
                .toList();
        if (matches.isEmpty()) {
            hideSuggestions();
            return;
        }
        productSuggestionList.setItems(FXCollections.observableArrayList(matches));
        productSuggestionList.setVisible(true);
        productSuggestionList.setManaged(true);
    }

    private void hideSuggestions() {
        productSuggestionList.setVisible(false);
        productSuggestionList.setManaged(false);
    }

    private void selectProduct(Product p) {
        selectedProduct = p;
        productSearchField.setText(p.getProductName());
        productSearchField.positionCaret(productSearchField.getText().length());
        String upc = p.getUpc() == null || p.getUpc().isBlank() ? "-" : p.getUpc();
        selectedProductLabel.setText("Dipilih: " + p.getProductName() + "  (UPC: " + upc
                + ", Stok: " + p.getQuantityInStock() + ")");
        hideSuggestions();
    }

    private void refreshTable() {
        defectsTable.setItems(FXCollections.observableArrayList(DefectService.getInstance().getAll()));
    }

    private Stage currentStage() {
        return (Stage) defectsTable.getScene().getWindow();
    }

    @FXML
    private void handleSave() {
        Product product = selectedProduct;
        if (product == null) {
            formMessage.setText("Cari dan pilih barang yang rusak terlebih dahulu (nama atau kode UPC).");
            return;
        }
        LocalDate tanggal = datePicker.getValue();
        if (tanggal == null) {
            formMessage.setText("Tanggal wajib diisi.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(qtyField.getText().trim());
        } catch (NumberFormatException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Input Tidak Valid");
            alert.setHeaderText(null);
            alert.setContentText("Input jumlah/harga harus berupa angka!");
            alert.showAndWait();
            return;
        }
        if (qty <= 0) {
            formMessage.setText("Jumlah rusak harus lebih dari 0.");
            return;
        }

        Optional<Product> fresh = ProductService.getInstance().findById(product.getId());
        if (fresh.isEmpty()) {
            formMessage.setText("Produk tidak ditemukan (mungkin sudah dihapus).");
            return;
        }
        Product current = fresh.get();
        if (qty > current.getQuantityInStock()) {
            formMessage.setText("Jumlah melebihi stok yang ada. Sisa stok: " + current.getQuantityInStock());
            return;
        }

        String keterangan = JsonDataUtil.sanitize(noteField.getText() == null ? "" : noteField.getText().trim());
        if (keterangan.isEmpty()) {
            keterangan = "Tidak ada keterangan";
        }

        double nilaiKerugian = qty * current.getRetailPrice();

        LinkedHashMap<String, String> ringkasan = new LinkedHashMap<>();
        ringkasan.put("Produk", current.getProductName());
        ringkasan.put("Jumlah Rusak", String.valueOf(qty));
        ringkasan.put("Nilai Kerugian", Formatters.rupiah(nilaiKerugian));
        boolean ok = ConfirmDialog.show(currentStage(), Session.getUsername(),
                "Simpan catatan barang rusak ini?", ringkasan);
        if (!ok) {
            return;
        }

        DefectLog log = new DefectLog(DefectService.getInstance().nextId(), current.getId(),
                current.getProductName(), qty, keterangan, tanggal, nilaiKerugian);
        DefectService.getInstance().addDefect(log);

        // R06.1/R06.2: kurangi stok inventaris, terpisah dari pencatatan penjualan.
        current.reduceStock(qty);
        ProductService.getInstance().updateProduct(current);

        refreshTable();
        clearForm();
        formMessage.setText("Barang rusak berhasil dicatat dan stok telah dikurangi.");
    }

    private void clearForm() {
        selectedProduct = null;
        productSearchField.clear();
        selectedProductLabel.setText("Belum ada produk dipilih");
        hideSuggestions();
        qtyField.clear();
        noteField.clear();
        datePicker.setValue(LocalDate.now());
    }
}
