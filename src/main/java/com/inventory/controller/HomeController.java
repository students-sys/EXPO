package com.inventory.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

import com.inventory.model.Product;
import com.inventory.service.DefectService;
import com.inventory.service.ProductService;
import com.inventory.service.TransactionService;
import com.inventory.util.Formatters;
import com.inventory.util.Session;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Paint;
import javafx.scene.text.Font;
import javafx.scene.layout.VBox;

/**
 * UC "Lihat Dashboard" (shared) - R05: peringatan kadaluarsa otomatis tanpa
 * perlu diminta manual, plus grafik stok. Aksi cepat menyesuaikan peran
 * pengguna yang sedang login.
 */
public class HomeController implements Refreshable {

    @FXML
    private Label welcomeLabel;
    @FXML
    private Label roleSubtitle;
    @FXML
    private Label lblTotalStock;
    @FXML
    private Label lblRevenueToday;
    @FXML
    private Label lblNearExpiryCount;
    @FXML
    private Label lblDefectCount;

    @FXML
    private TableView<Product> expiryTable;
    @FXML
    private TableColumn<Product, String> colExpName;
    @FXML
    private TableColumn<Product, String> colExpCategory;
    @FXML
    private TableColumn<Product, Integer> colExpStock;
    @FXML
    private TableColumn<Product, String> colExpDate;
    @FXML
    private TableColumn<Product, String> colExpDays;

    @FXML
    private BarChart<String, Number> stockChart;
    @FXML
    private javafx.scene.control.ScrollPane stockChartScroll;
    @FXML
    private PieChart topStockPieChart;

    /** Lebar minimum per batang (px) supaya nama produk di bawahnya tidak berdesakan. */
    private static final double MIN_WIDTH_PER_BAR = 55;

    @FXML
    private VBox staffQuickActions;
    @FXML
    private VBox ownerQuickActions;

    @Override
    public void init() {
        boolean owner = Session.isOwner();

        String tanggalHariIni = LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Formatters.localeId()));
        welcomeLabel.setText("Selamat datang, " + Session.getUsername());
        roleSubtitle.setText("Dashboard " + Session.getRole().getLabel() + " - " + capitalize(tanggalHariIni));

        staffQuickActions.setVisible(!owner);
        staffQuickActions.setManaged(!owner);
        ownerQuickActions.setVisible(owner);
        ownerQuickActions.setManaged(owner);

        setupExpiryTable();
        refreshMetrics();
        configureChartStyling();
        // refreshChart() dipanggil TERAKHIR karena ia mengatur ulang lebar chart
        // dan rotasi label sumbu-X sesuai jumlah produk; kalau configureChartStyling()
        // dipanggil sesudahnya, rotasi label akan tertimpa balik ke 0.
        refreshChart();
        refreshTopStockPie();
    }

    private void setupExpiryTable() {
        colExpName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colExpCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colExpStock.setCellValueFactory(new PropertyValueFactory<>("quantityInStock"));
        colExpDate.setCellValueFactory(new PropertyValueFactory<>("expiryDateDisplay"));
        colExpDays.setCellValueFactory(new PropertyValueFactory<>("daysUntilExpiryDisplay"));

        expiryTable.setRowFactory(tv -> new TableRow<Product>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-near-expiry", "row-expired");
                if (item != null && !empty) {
                    if (item.isExpired()) {
                        getStyleClass().add("row-expired");
                    } else if (item.isNearExpiry()) {
                        getStyleClass().add("row-near-expiry");
                    }
                }
            }
        });

        List<Product> nearExpiry = ProductService.getInstance().getNearExpiryProducts();
        expiryTable.setItems(FXCollections.observableArrayList(nearExpiry));
    }

    private void refreshMetrics() {
        ProductService productService = ProductService.getInstance();
        TransactionService transactionService = TransactionService.getInstance();
        DefectService defectService = DefectService.getInstance();
        LocalDate now = LocalDate.now();

        lblTotalStock.setText(Formatters.rupiah(productService.totalStockValue()));
        lblRevenueToday.setText(Formatters.rupiah(transactionService.totalRevenueToday()));
        lblNearExpiryCount.setText(String.valueOf(productService.getNearExpiryProducts().size()));
        lblDefectCount.setText(String.valueOf(defectService.getForMonth(now.getYear(), now.getMonthValue()).size()));
    }

    private void refreshChart() {
        stockChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Stok Saat Ini");
        List<Product> allProducts = ProductService.getInstance().getAll();
        for (Product p : allProducts) {
            XYChart.Data<String, Number> data = new XYChart.Data<>(p.getProductName(), p.getQuantityInStock());
            data.setExtraValue(p);
            series.getData().add(data);
        }
        stockChart.getData().add(series);

        // Perlebar chart mengikuti jumlah produk supaya nama produk di bawah setiap
        // batang (label CategoryAxis) tidak berdesakan/tumpang-tindih ketika datanya
        // banyak. ScrollPane pembungkus (lihat home.fxml) membuatnya bisa digeser
        // ke samping bila lebar total melebihi lebar panel.
        double width = Math.max(600, allProducts.size() * MIN_WIDTH_PER_BAR);
        stockChart.setPrefWidth(width);
        stockChart.setMinWidth(width);

        // Kalau produknya banyak, miringkan label supaya nama panjang tetap
        // terbaca tanpa saling menimpa, walau chart-nya sudah dilebarkan.
        stockChart.getXAxis().setTickLabelRotation(allProducts.size() > 8 ? -35 : 0);

        Platform.runLater(() -> applySeriesColors(series));
    }

    /**
     * UC "Lihat Dashboard": pie chart 5 produk dengan stok terbanyak saat ini,
     * supaya Owner/Staff cepat tahu barang mana yang paling menumpuk di gudang.
     * Legend (titik warna) di bawah chart sengaja dimatikan supaya tampilan
     * tidak ramai; nama produk + persentase terhadap total top-5 langsung
     * ditampilkan sebagai label leader-line pada tiap potongan (slice).
     * Jumlah stok tetap bisa dilihat lewat tooltip saat kursor diarahkan
     * ke tiap potongan.
     */
    private void refreshTopStockPie() {
        List<Product> top5 = ProductService.getInstance().getAll().stream()
                .sorted(Comparator.comparingInt(Product::getQuantityInStock).reversed())
                .limit(5)
                .toList();

        int total = top5.stream().mapToInt(Product::getQuantityInStock).sum();

        List<PieChart.Data> pieData = new java.util.ArrayList<>();
        for (Product p : top5) {
            double percent = total == 0 ? 0.0 : (p.getQuantityInStock() * 100.0 / total);
            String label = p.getProductName() + " (" + Formatters.percent(percent) + ")";
            pieData.add(new PieChart.Data(label, p.getQuantityInStock()));
        }
        topStockPieChart.setData(FXCollections.observableArrayList(pieData));
        topStockPieChart.setTitle(null);
        topStockPieChart.setLegendVisible(false);
        topStockPieChart.setLabelsVisible(true);

        Platform.runLater(() -> {
            for (int i = 0; i < pieData.size(); i++) {
                PieChart.Data d = pieData.get(i);
                Product p = top5.get(i);
                if (d.getNode() != null) {
                    Tooltip.install(d.getNode(), new Tooltip(p.getProductName() + "\nStok: " + p.getQuantityInStock()));
                }
            }
        });
    }

    private void configureChartStyling() {
        stockChart.setTitle(null);
        stockChart.setLegendVisible(false);
        stockChart.setAnimated(false);
        stockChart.setCategoryGap(18);
        stockChart.setBarGap(4);
        stockChart.setStyle("-fx-background-color: transparent;");
        stockChart.getXAxis().setLabel("Nama Produk");
        stockChart.getYAxis().setLabel("Jumlah Stok");
        Node plotBackground = stockChart.lookup(".chart-plot-background");
        if (plotBackground != null) {
            plotBackground.setStyle("-fx-background-color: #fffdf7; -fx-border-color: #efd7a7; -fx-border-radius: 10;");
        }
        // Gaya sumbu disamakan dengan chart di halaman Laporan Keuangan supaya
        // tampilan keduanya konsisten, hanya data (nama produk) yang berbeda.
        stockChart.getXAxis().setTickLabelFill(Paint.valueOf("#6b4a20"));
        stockChart.getYAxis().setTickLabelFill(Paint.valueOf("#6b4a20"));
        stockChart.getXAxis().setTickLabelFont(Font.font("Segoe UI", 12));
        stockChart.getYAxis().setTickLabelFont(Font.font("Segoe UI", 12));
    }

    /**
     * Mewarnai tiap batang sesuai level stok, menambahkan label jumlah stok tepat
     * DI ATAS setiap batang (bukan menimpa batangnya), dan tooltip detail saat
     * di-hover. Nama produk sendiri sudah tampil di bawah tiap batang lewat label
     * bawaan CategoryAxis (lihat pengaturan tickLabelRotation di refreshChart()).
     */
    private void applySeriesColors(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Node node = data.getNode();
            if (node == null) {
                continue;
            }
            int stock = data.getYValue() == null ? 0 : data.getYValue().intValue();
            String color = stock <= 10 ? "#d85d3d" : stock <= 25 ? "#f2a93b" : "#2e8b57";
            node.setStyle("-fx-bar-fill: " + color + "; -fx-background-color: " + color + ";");

            Object extra = data.getExtraValue();
            Product product = extra instanceof Product ? (Product) extra : null;
            String productName = product == null ? String.valueOf(data.getXValue()) : product.getProductName();
            Tooltip.install(node, new Tooltip(productName + "\nStok: " + stock));

            if (node instanceof StackPane stackPane) {
                Label valueLabel = new Label(String.valueOf(stock));
                valueLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #3f3f3f;");
                stackPane.getChildren().add(valueLabel);
                StackPane.setAlignment(valueLabel, Pos.TOP_CENTER);
                StackPane.setMargin(valueLabel, new Insets(-18, 0, 0, 0));
            }
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @FXML
    private void goToProducts() {
        Navigator.toProducts();
    }

    @FXML
    private void goToDefects() {
        Navigator.toDefects();
    }

    @FXML
    private void goToTransactions() {
        Navigator.toTransactions();
    }

    @FXML
    private void goToReport() {
        Navigator.toReport();
    }
}
