package com.inventory.service;

import com.inventory.model.DefectLog;
import com.inventory.model.Transaction;
import com.inventory.util.Formatters;
import com.inventory.util.PdfReportWriter;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * UC08 Otomatisasi Laporan Finansial Bulanan. Mengakumulasikan seluruh
 * antrian transaksi (Queue) dan log kerugian (ArrayList) pada satu periode
 * menjadi satu rekapitulasi laba-rugi (R08.1), dengan pengurangan akibat
 * barang kadaluarsa dan rusak (R08.2).
 */
public final class ReportService {

    private static final ReportService INSTANCE = new ReportService();

    private ReportService() {
    }

    public static ReportService getInstance() {
        return INSTANCE;
    }

    public static final class MonthlyReport {
        public final int year;
        public final int month;
        public final double grossRevenue;
        public final double defectLoss;
        public final double expiredLoss;
        public final double netProfit;
        public final int transactionCount;
        public final List<Transaction> transactions;
        public final List<DefectLog> defects;

        MonthlyReport(int year, int month, double grossRevenue, double defectLoss, double expiredLoss,
                      int transactionCount, List<Transaction> transactions, List<DefectLog> defects) {
            this.year = year;
            this.month = month;
            this.grossRevenue = grossRevenue;
            this.defectLoss = defectLoss;
            this.expiredLoss = expiredLoss;
            this.netProfit = grossRevenue - defectLoss - expiredLoss;
            this.transactionCount = transactionCount;
            this.transactions = transactions;
            this.defects = defects;
        }

        public String monthLabel() {
            return LocalDate.of(year, month, 1).getMonth().getDisplayName(TextStyle.FULL, Formatters.localeId())
                    + " " + year;
        }
    }

    /** R08.1: rekapitulasi laba-rugi otomatis untuk satu periode bulan/tahun. */
    public MonthlyReport generate(int year, int month) {
        TransactionService tx = TransactionService.getInstance();
        DefectService defectService = DefectService.getInstance();
        ProductService productService = ProductService.getInstance();

        List<Transaction> monthTx = tx.getForMonth(year, month);
        List<DefectLog> monthDefects = defectService.getForMonth(year, month);

        double revenue = tx.totalRevenueForMonth(year, month);
        double defectLoss = defectService.totalLossForMonth(year, month);
        double expiredLoss = productService.expiredLossValueForMonth(year, month);

        return new MonthlyReport(year, month, revenue, defectLoss, expiredLoss, monthTx.size(), monthTx, monthDefects);
    }

    /** R08 + SDD 3.5: "Generate File Laporan" lalu "Simpan atau Unduh" sebagai berkas PDF. */
    public Path exportToPdf(MonthlyReport report) {
        List<String> lines = new ArrayList<>();
        lines.add("Laporan Keuangan Bulanan - SIBUK (Hazel Frozen Food)");
        lines.add("Periode: " + report.monthLabel());
        lines.add(" ");
        lines.add("Total Pemasukan / Laba Kotor  : " + Formatters.rupiah(report.grossRevenue));
        lines.add("Kerugian Barang Rusak         : " + Formatters.rupiah(report.defectLoss));
        lines.add("Kerugian Barang Kadaluarsa    : " + Formatters.rupiah(report.expiredLoss));
        lines.add("Laba Bersih                   : " + Formatters.rupiah(report.netProfit));
        lines.add("Jumlah Transaksi Tercatat     : " + report.transactionCount);
        lines.add(" ");
        lines.add("Rincian Transaksi Penjualan:");
        if (report.transactions.isEmpty()) {
            lines.add("  (tidak ada transaksi pada periode ini)");
        } else {
            for (Transaction t : report.transactions) {
                lines.add("  #" + t.getOrderId() + "  " + t.getProductName() + "  x" + t.getQuantity() +
                        "  " + Formatters.rupiah(t.getTotalPaid()) + "  (" + t.getTransactionTimeString() + ")");
            }
        }
        lines.add(" ");
        lines.add("Rincian Barang Rusak:");
        if (report.defects.isEmpty()) {
            lines.add("  (tidak ada catatan barang rusak pada periode ini)");
        } else {
            for (DefectLog d : report.defects) {
                lines.add("  #" + d.getId() + "  " + d.getProductName() + "  x" + d.getQuantity() +
                        "  " + Formatters.rupiah(d.getNilaiKerugian()) + "  - " + d.getKeterangan() +
                        " (" + d.getTanggalDisplay() + ")");
            }
        }

        String fileName = String.format("laporan-bulanan-%04d-%02d.pdf", report.year, report.month);
        Path target = Paths.get("reports", fileName);
        PdfReportWriter.write(target, lines);
        return target;
    }
}
