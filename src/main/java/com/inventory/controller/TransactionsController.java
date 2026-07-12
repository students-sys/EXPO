package com.inventory.controller;

import com.inventory.model.Product;
import com.inventory.model.Transaction;
import com.inventory.service.ProductService;
import com.inventory.service.TransactionService;
import com.inventory.util.ConfirmDialog;
import com.inventory.util.JsonDataUtil;
import com.inventory.util.Formatters;
import com.inventory.util.Session;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

/**
 * UC "Proses Transaksi Penjualan" (include "Simpan Riwayat Transaksi"). Riwayat
 * transaksi dikelola lewat {@link TransactionService} yang memakai struktur
 * data Queue (FIFO) sesuai SRS 1.3.
 */
public class TransactionsController implements Refreshable {

    @FXML
    private TextField searchField;
    @FXML
    private TableView<Transaction> transactionsTable;
    @FXML
    private TableColumn<Transaction, Integer> colOrderId;
    @FXML
    private TableColumn<Transaction, String> colProduct;
    @FXML
    private TableColumn<Transaction, Integer> colQty;
    @FXML
    private TableColumn<Transaction, String> colTotal;
    @FXML
    private TableColumn<Transaction, String> colBuyer;
    @FXML
    private TableColumn<Transaction, String> colTime;

    @FXML
    private TextField productSearchField;
    @FXML
    private ListView<Product> productSuggestionList;
    @FXML
    private Label selectedProductLabel;
    @FXML
    private TextField qtyField;
    @FXML
    private Label totalPreviewLabel;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private TextField emailField;
    @FXML
    private Label formMessage;

    private Transaction selectedTransaction;
    private Product selectedProduct;

    @Override
    public void init() {
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("totalPaidDisplay"));
        colBuyer.setCellValueFactory(new PropertyValueFactory<>("buyerDisplay"));
        colTime.setCellValueFactory(new PropertyValueFactory<>("transactionTimeString"));

        transactionsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, chosen) -> {
            selectedTransaction = chosen;
        });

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

        // UC "Cari Produk saat Transaksi": ketik nama ATAU kode UPC, daftar saran
        // muncul otomatis di bawah field supaya staf tidak perlu men-scroll
        // dropdown panjang saat pembeli membeli banyak jenis barang.
        productSearchField.textProperty().addListener((obs, old, val) -> {
            // Kalau teks di field sama persis dengan nama produk yang sudah
            // terpilih, jangan tampilkan lagi saran (baru saja dipilih user).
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

        qtyField.textProperty().addListener((obs, old, val) -> updateTotalPreview());

        searchField.textProperty().addListener((obs, old, val) -> refreshTable(val));

        refreshTable("");
        handleClear();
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
        updateTotalPreview();
    }

    private void updateTotalPreview() {
        if (selectedProduct == null) {
            totalPreviewLabel.setText("Rp 0");
            return;
        }
        try {
            int qty = Integer.parseInt(qtyField.getText().trim());
            totalPreviewLabel.setText(Formatters.rupiah(qty * selectedProduct.getRetailPrice()));
        } catch (Exception e) {
            totalPreviewLabel.setText("Rp 0");
        }
    }

    private void refreshTable(String query) {
        List<Transaction> all = TransactionService.getInstance().getAll();
        String q = query == null ? "" : query.trim().toLowerCase();
        ObservableList<Transaction> filtered = FXCollections.observableArrayList();
        for (Transaction t : all) {
            if (q.isEmpty() || t.getProductName().toLowerCase().contains(q)
                    || t.getBuyerDisplay().toLowerCase().contains(q)) {
                filtered.add(t);
            }
        }
        // Terbaru di atas untuk kemudahan tinjauan, walau penyimpanan tetap FIFO (Queue).
        filtered.sort((a, b) -> Integer.compare(b.getOrderId(), a.getOrderId()));
        transactionsTable.setItems(filtered);
    }

    private Stage currentStage() {
        return (Stage) transactionsTable.getScene().getWindow();
    }

    @FXML
    private void handleProcess() {
        Product product = selectedProduct;
        if (product == null) {
            formMessage.setText("Cari dan pilih produk terlebih dahulu (nama atau kode UPC).");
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
            formMessage.setText("Jumlah harus lebih dari 0.");
            return;
        }
        // Ambil data stok terkini (bukan objek lama dari combo box) untuk validasi akurat.
        Optional<Product> fresh = ProductService.getInstance().findById(product.getId());
        if (fresh.isEmpty()) {
            formMessage.setText("Produk tidak ditemukan (mungkin sudah dihapus).");
            return;
        }
        Product current = fresh.get();
        if (qty > current.getQuantityInStock()) {
            formMessage.setText("Stok tidak mencukupi. Sisa stok: " + current.getQuantityInStock());
            return;
        }

        double total = qty * current.getRetailPrice();
        LinkedHashMap<String, String> ringkasan = new LinkedHashMap<>();
        ringkasan.put("Produk", current.getProductName());
        ringkasan.put("Jumlah", String.valueOf(qty));
        ringkasan.put("Total", Formatters.rupiah(total));

        boolean ok = ConfirmDialog.show(currentStage(), Session.getUsername(), "Proses transaksi ini?", ringkasan);
        if (!ok) {
            return;
        }

        String firstName = safe(firstNameField.getText());
        String lastName = safe(lastNameField.getText());
        String email = safe(emailField.getText());

        Transaction t = new Transaction(TransactionService.getInstance().nextOrderId(), current.getId(),
                current.getProductName(), qty, total, LocalDateTime.now(),
                firstName.isEmpty() ? "-" : firstName, lastName.isEmpty() ? "-" : lastName,
                email.isEmpty() ? "-" : email);

        TransactionService.getInstance().recordTransaction(t);

        current.reduceStock(qty);
        ProductService.getInstance().updateProduct(current);

        refreshTable(searchField.getText());
        handleClear();
        formMessage.setText("Transaksi #" + t.getOrderId() + " berhasil diproses.");
    }

    @FXML
    private void handleDelete() {
        if (selectedTransaction == null) {
            formMessage.setText("Pilih transaksi pada tabel untuk dibatalkan.");
            return;
        }
        LinkedHashMap<String, String> ringkasan = new LinkedHashMap<>();
        ringkasan.put("No. Order", String.valueOf(selectedTransaction.getOrderId()));
        ringkasan.put("Produk", selectedTransaction.getProductName());
        boolean ok = ConfirmDialog.show(currentStage(), Session.getUsername(),
                "Batalkan transaksi ini? Stok akan dikembalikan.", ringkasan);
        if (!ok) {
            return;
        }

        // Kembalikan stok bila produk masih ada di katalog.
        ProductService.getInstance().findById(selectedTransaction.getProductId()).ifPresent(p -> {
            p.setQuantityInStock(p.getQuantityInStock() + selectedTransaction.getQuantity());
            ProductService.getInstance().updateProduct(p);
        });

        TransactionService.getInstance().deleteByOrderId(selectedTransaction.getOrderId());
        refreshTable(searchField.getText());
        formMessage.setText("Transaksi dibatalkan dan stok dikembalikan.");
    }

    private void handleClear() {
        selectedProduct = null;
        productSearchField.clear();
        selectedProductLabel.setText("Belum ada produk dipilih");
        hideSuggestions();
        qtyField.clear();
        firstNameField.clear();
        lastNameField.clear();
        emailField.clear();
        totalPreviewLabel.setText("Rp 0");
        formMessage.setText("");
    }

    private String safe(String s) {
        return JsonDataUtil.sanitize(s == null ? "" : s.trim());
    }
}
