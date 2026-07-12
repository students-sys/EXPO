package com.inventory.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import com.inventory.util.Formatters;

/**
 * Representasi satu baris data produk/barang di gudang.
 * Kumpulan Product disimpan di dalam ArrayList (lihat {@link com.inventory.service.ProductService})
 * sesuai kekangan SRS 2.4.c / SDD 1.3 (manajemen katalog stok wajib memakai ArrayList).
 */
public class Product {

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /** Ambang jumlah hari sebelum kadaluarsa untuk memicu status "Segera" (kuning). */
    public static final int EXPIRY_WARNING_DAYS = 15;

    private int id;
    private String upc;
    private String productName;
    private double retailPrice;
    private int quantityInStock;
    private String manufacturer;
    private String category;
    private LocalDate expiryDate;

    public Product(int id, String upc, String productName, double retailPrice, int quantityInStock,
                   String manufacturer, String category, LocalDate expiryDate) {
        this.id = id;
        this.upc = upc;
        this.productName = productName;
        this.retailPrice = retailPrice;
        this.quantityInStock = quantityInStock;
        this.manufacturer = manufacturer;
        this.category = category;
        this.expiryDate = expiryDate;
    }

    // ----- Getters (dipakai juga oleh JavaFX TableView PropertyValueFactory) -----
    public int getId() { return id; }
    public String getUpc() { return upc; }
    public String getProductName() { return productName; }
    public double getRetailPrice() { return retailPrice; }
    public int getQuantityInStock() { return quantityInStock; }
    public String getManufacturer() { return manufacturer; }
    public String getCategory() { return category; }
    public LocalDate getExpiryDate() { return expiryDate; }

    public String getExpiryDateDisplay() {
        return expiryDate == null ? "-" : expiryDate.format(DISPLAY_FORMAT);
    }

    public String getRetailPriceDisplay() {
        return Formatters.rupiah(retailPrice);
    }

    // ----- Setters -----
    public void setId(int id) { this.id = id; }
    public void setUpc(String upc) { this.upc = upc; }
    public void setProductName(String productName) { this.productName = productName; }
    public void setRetailPrice(double retailPrice) { this.retailPrice = retailPrice; }
    public void setQuantityInStock(int quantityInStock) { this.quantityInStock = quantityInStock; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public void setCategory(String category) { this.category = category; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    /**
     * R05.1: perulangan pengecekan tanggal pada memori (ArrayList) - dipakai oleh
     * ProductService untuk menghitung selisih hari terhadap tanggal hari ini.
     */
    public long daysUntilExpiry() {
        if (expiryDate == null) return Long.MAX_VALUE;
        return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    /** Kadaluarsa (merah) jika tanggal kadaluarsa sudah lewat ATAU persis hari ini. */
    public boolean isExpired() {
        return expiryDate != null && daysUntilExpiry() <= 0;
    }

    /** Teks siap-tampil untuk kolom "Sisa Hari" pada tabel peringatan kadaluarsa. */
    public String getDaysUntilExpiryDisplay() {
        if (expiryDate == null) return "-";
        long days = daysUntilExpiry();
        if (days < 0) return "Lewat " + Math.abs(days) + " hari";
        if (days == 0) return "Hari ini";
        return days + " hari";
    }

    /** Label status singkat dipakai pada badge UI ("Aman" / "Segera" / "Kadaluarsa"). */
    public String getStatusLabel() {
        if (isExpired()) return "Kadaluarsa";
        if (isNearExpiry()) return "Segera";
        return "Aman";
    }

    /**
     * Segera kadaluarsa (kuning): sisa hari &lt;= {@link #EXPIRY_WARNING_DAYS} (15 hari).
     * Barang yang sudah lewat/hari ini tetap true di sini, tapi {@link #isExpired()}
     * selalu dicek lebih dulu di UI supaya warnanya jadi merah, bukan kuning.
     * Barang aman (hijau/putih) adalah yang sisa harinya lebih dari 15 hari.
     */
    public boolean isNearExpiry() {
        return expiryDate != null && daysUntilExpiry() <= EXPIRY_WARNING_DAYS;
    }

    public void reduceStock(int quantity) {
        this.quantityInStock = Math.max(0, this.quantityInStock - quantity);
    }

    /** Format CSV: id,upc,productName,retailPrice,quantityInStock,manufacturer,category,expiryDate(ISO atau kosong) */
    public String toCsvRow() {
        String exp = expiryDate == null ? "" : expiryDate.toString();
        return id + "," + upc + "," + productName + "," + retailPrice + "," +
                quantityInStock + "," + manufacturer + "," + category + "," + exp;
    }
}
