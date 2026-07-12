package com.inventory.service;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import com.inventory.model.Transaction;
import com.inventory.util.DataPaths;
import com.inventory.util.JsonDataUtil;

/**
 * UC08: log transaksi penjualan (masuk/keluar kas) dikelola dengan struktur
 * data Queue (FIFO) sesuai definisi pada SRS 1.3 / SDD 1.4 - transaksi diproses
 * berurutan sesuai urutan kedatangan menggunakan offer()/poll().
 */
public final class TransactionService {

    // PENTING: FILE_PATH/HEADER harus dideklarasikan sebelum INSTANCE (lihat catatan di UserService).
    private static final Path FILE_PATH = DataPaths.dataFile("transactions.json");
    private static final String HEADER = "orderId,productId,productName,quantity,totalPaid,transactionTime,firstName,lastName,email";
    private static final TransactionService INSTANCE = new TransactionService();

    /**
     * Syarat SRS/SDD: antrian log transaksi WAJIB memakai struktur data Queue.
     */
    private final Queue<Transaction> transactionQueue = new LinkedList<>();

    private TransactionService() {
        load();
    }

    public static TransactionService getInstance() {
        return INSTANCE;
    }

    private void load() {
        JsonDataUtil.ensureDataFile(FILE_PATH, DataPaths.dataFile(FILE_PATH.getFileName().toString().replace(".json", ".csv")));
        List<String> lines = JsonDataUtil.readDataLines(FILE_PATH);
        for (String line : lines) {
            String[] p = JsonDataUtil.split(line);
            if (p.length < 9) {
                continue;
            }
            try {
                Transaction t = new Transaction(
                        Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2], Integer.parseInt(p[3]),
                        Double.parseDouble(p[4]), Transaction.parseTime(p[5]), p[6], p[7], p[8]);
                transactionQueue.offer(t);
            } catch (Exception ignored) {
                // baris rusak dilewati
            }
        }
    }

    public void save() {
        List<String> rows = new ArrayList<>();
        for (Transaction t : transactionQueue) {
            rows.add(t.toCsvRow());
        }
        JsonDataUtil.writeDataLines(FILE_PATH, HEADER, rows);
    }

    /**
     * R08 & UC "Proses Transaksi Penjualan": memasukkan transaksi baru ke ekor
     * antrian (FIFO).
     */
    public void recordTransaction(Transaction t) {
        transactionQueue.offer(t);
        save();
    }

    public List<Transaction> getAll() {
        return new ArrayList<>(transactionQueue);
    }

    public int nextOrderId() {
        return transactionQueue.stream().mapToInt(Transaction::getOrderId).max().orElse(0) + 1;
    }

    public boolean deleteByOrderId(int orderId) {
        boolean removed = transactionQueue.removeIf(t -> t.getOrderId() == orderId);
        if (removed) {
            save();
        }
        return removed;
    }

    public List<Transaction> getForMonth(int year, int month) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactionQueue) {
            LocalDateTime time = t.getTransactionTime();
            if (time.getYear() == year && time.getMonthValue() == month) {
                result.add(t);
            }
        }
        return result;
    }

    /**
     * R08.1: rekapitulasi total pemasukan (laba kotor) untuk satu periode
     * bulan.
     */
    public double totalRevenueForMonth(int year, int month) {
        double total = 0;
        for (Transaction t : getForMonth(year, month)) {
            total += t.getTotalPaid();
        }
        return total;
    }

    public double totalRevenueToday() {
        LocalDateTime now = LocalDateTime.now();
        double total = 0;
        for (Transaction t : transactionQueue) {
            LocalDateTime time = t.getTransactionTime();
            if (time.toLocalDate().equals(now.toLocalDate())) {
                total += t.getTotalPaid();
            }
        }
        return total;
    }
}
