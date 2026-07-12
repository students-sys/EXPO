package com.inventory.controller;

import com.inventory.service.ReportService;
import com.inventory.util.Formatters;
import com.inventory.util.Session;

import java.nio.file.Path;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.paint.Paint;
import javafx.scene.text.Font;
import javafx.util.StringConverter;

/**
 * UC07 Visualisasi Grafik + UC08 Otomatisasi Laporan Finansial Bulanan. SR02:
 * halaman ini hanya dimuat untuk peran Owner (digerbang dari MainController);
 * pemeriksaan tambahan tetap dilakukan di sini sebagai pertahanan berlapis.
 */
public class ReportController implements Refreshable {

    @FXML
    private ComboBox<Integer> monthCombo;
    @FXML
    private ComboBox<Integer> yearCombo;
    @FXML
    private Label lblRevenue;
    @FXML
    private Label lblDefectLoss;
    @FXML
    private Label lblExpiredLoss;
    @FXML
    private Label lblNetProfit;
    @FXML
    private BarChart<String, Number> reportChart;
    @FXML
    private Label formMessage;

    private ReportService.MonthlyReport currentReport;

    @Override
    public void init() {
        if (!Session.isOwner()) {
            formMessage.setText("Akses ditolak. Laporan keuangan hanya untuk akun Owner (SR02).");
            monthCombo.setDisable(true);
            yearCombo.setDisable(true);
            return;
        }

        List<Integer> months = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            months.add(m);
        }
        monthCombo.setItems(FXCollections.observableArrayList(months));
        monthCombo.setConverter(new StringConverter<Integer>() {
            @Override
            public String toString(Integer m) {
                return m == null ? "" : Month.of(m).getDisplayName(TextStyle.FULL, Formatters.localeId());
            }

            @Override
            public Integer fromString(String s) {
                return null;
            }
        });

        LocalDate now = LocalDate.now();
        List<Integer> years = new ArrayList<>();
        for (int y = now.getYear() - 2; y <= now.getYear() + 1; y++) {
            years.add(y);
        }
        yearCombo.setItems(FXCollections.observableArrayList(years));

        monthCombo.setValue(now.getMonthValue());
        yearCombo.setValue(now.getYear());

        configureChartStyling();
        handleGenerate();
    }

    @FXML
    private void handleGenerate() {
        if (!Session.isOwner()) {
            return;
        }
        Integer month = monthCombo.getValue();
        Integer year = yearCombo.getValue();
        if (month == null || year == null) {
            formMessage.setText("Pilih bulan dan tahun terlebih dahulu.");
            return;
        }

        currentReport = ReportService.getInstance().generate(year, month);

        lblRevenue.setText(Formatters.rupiah(currentReport.grossRevenue));
        lblDefectLoss.setText(Formatters.rupiah(currentReport.defectLoss));
        lblExpiredLoss.setText(Formatters.rupiah(currentReport.expiredLoss));
        lblNetProfit.setText(Formatters.rupiah(currentReport.netProfit));

        reportChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Kinerja Bulan Ini");
        series.getData().add(new XYChart.Data<>("Pemasukan", currentReport.grossRevenue));
        series.getData().add(new XYChart.Data<>("Rugi Rusak", currentReport.defectLoss));
        series.getData().add(new XYChart.Data<>("Rugi Kadaluarsa", currentReport.expiredLoss));
        series.getData().add(new XYChart.Data<>("Laba Bersih", currentReport.netProfit));
        reportChart.getData().add(series);
        Platform.runLater(() -> {
            applySeriesColors(series);
            annotateValues(series);
        });

        formMessage.setText("Laporan periode " + currentReport.monthLabel() + " berhasil ditampilkan.");
    }

    private void configureChartStyling() {
        reportChart.setLegendVisible(false);
        reportChart.setAnimated(false);
        reportChart.setCategoryGap(18);
        reportChart.setBarGap(4);
        reportChart.setTitle("Ringkasan Keuangan");
        reportChart.setStyle("-fx-background-color: transparent;");
        Node plotBackground = reportChart.lookup(".chart-plot-background");
        if (plotBackground != null) {
            plotBackground.setStyle("-fx-background-color: #fffdf7; -fx-border-color: #efd7a7; -fx-border-radius: 10;");
        }
        reportChart.getXAxis().setLabel("Kategori");
        reportChart.getYAxis().setLabel("Rupiah");
        reportChart.getXAxis().setTickLabelFill(Paint.valueOf("#6b4a20"));
        reportChart.getYAxis().setTickLabelFill(Paint.valueOf("#6b4a20"));
        reportChart.getXAxis().setTickLabelFont(Font.font("Segoe UI", 12));
        reportChart.getYAxis().setTickLabelFont(Font.font("Segoe UI", 12));
    }

    private void applySeriesColors(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Node node = data.getNode();
            if (node == null) {
                continue;
            }
            String color = switch (data.getXValue()) {
                case "Pemasukan" ->
                    "#2e8b57";
                case "Rugi Rusak" ->
                    "#d85d3d";
                case "Rugi Kadaluarsa" ->
                    "#b36b00";
                case "Laba Bersih" ->
                    "#3e8fda";
                default ->
                    "#6b4a20";
            };
            node.setStyle("-fx-bar-fill: " + color + "; -fx-background-color: " + color + ";");
        }
    }

    /**
     * Menambahkan keterangan nilai rupiah tepat di atas setiap batang chart
     * laporan (Pemasukan, Rugi Rusak, Rugi Kadaluarsa, Laba Bersih), supaya
     * angkanya langsung terbaca tanpa perlu menaksir dari sumbu-Y.
     */
    private void annotateValues(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            Node node = data.getNode();
            if (node == null) {
                continue;
            }
            double value = data.getYValue() == null ? 0 : data.getYValue().doubleValue();
            Label valueLabel = new Label(Formatters.rupiah(value));
            valueLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #3f3f3f;");
            if (node instanceof StackPane stackPane) {
                stackPane.getChildren().add(valueLabel);
                StackPane.setAlignment(valueLabel, Pos.TOP_CENTER);
                StackPane.setMargin(valueLabel, new Insets(-20, 0, 0, 0));
            }
        }
    }

    @FXML
    private void handleExport() {
        if (!Session.isOwner()) {
            return;
        }
        if (currentReport == null) {
            formMessage.setText("Tampilkan laporan terlebih dahulu sebelum mengunduh.");
            return;
        }
        Path path = ReportService.getInstance().exportToPdf(currentReport);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Laporan Diunduh");
        alert.setHeaderText(null);
        alert.setContentText("Laporan berhasil disimpan di:\n" + path.toAbsolutePath());
        alert.showAndWait();
    }
}
