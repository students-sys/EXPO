package com.inventory.model;

import com.inventory.util.Formatters;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Satu catatan kerugian akibat barang rusak (defect log), terpisah dari
 * riwayat transaksi penjualan agar kalkulasi laba-rugi akhir bulan akurat
 * (SRS 3.6 UC06 / R06.2).
 */
public class DefectLog {

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private int id;
    private int productId;
    private String productName;
    private int quantity;
    private String keterangan;
    private LocalDate tanggal;
    private double nilaiKerugian;

    public DefectLog(int id, int productId, String productName, int quantity, String keterangan,
                      LocalDate tanggal, double nilaiKerugian) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.keterangan = keterangan;
        this.tanggal = tanggal;
        this.nilaiKerugian = nilaiKerugian;
    }

    public int getId() { return id; }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public String getKeterangan() { return keterangan; }
    public LocalDate getTanggal() { return tanggal; }
    public String getTanggalDisplay() { return tanggal.format(DISPLAY_FORMAT); }

    /** Nilai rupiah kerugian, dihitung & disimpan saat kejadian dicatat (harga saat itu). */
    public double getNilaiKerugian() { return nilaiKerugian; }

    public String getNilaiKerugianDisplay() {
        return Formatters.rupiah(nilaiKerugian);
    }

    /** Format CSV: id,productId,productName,quantity,keterangan,tanggal(ISO),nilaiKerugian */
    public String toCsvRow() {
        return id + "," + productId + "," + productName + "," + quantity + "," + keterangan + "," +
                tanggal + "," + nilaiKerugian;
    }
}
