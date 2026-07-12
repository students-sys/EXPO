package com.inventory.model;

import com.inventory.util.Formatters;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Satu baris transaksi penjualan. Kumpulan Transaction disimpan di dalam
 * struktur data Queue (FIFO) sesuai SRS 1.3 & SDD 1.4 - lihat
 * {@link com.inventory.service.TransactionService}.
 */
public class Transaction {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int orderId;
    private int productId;
    private String productName;
    private int quantity;
    private double totalPaid;
    private LocalDateTime transactionTime;
    private String firstName;
    private String lastName;
    private String email;

    public Transaction(int orderId, int productId, String productName, int quantity, double totalPaid,
                        LocalDateTime transactionTime, String firstName, String lastName, String email) {
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.totalPaid = totalPaid;
        this.transactionTime = transactionTime;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
    }

    public int getOrderId() { return orderId; }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public double getTotalPaid() { return totalPaid; }
    public LocalDateTime getTransactionTime() { return transactionTime; }
    public String getTransactionTimeString() { return transactionTime.format(FORMAT); }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }

    public String getTotalPaidDisplay() {
        return Formatters.rupiah(totalPaid);
    }

    public String getBuyerDisplay() {
        String full = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        return full.isEmpty() ? "-" : full;
    }

    public void setOrderId(int orderId) { this.orderId = orderId; }

    /** Format CSV: orderId,productId,productName,quantity,totalPaid,transactionTime,firstName,lastName,email */
    public String toCsvRow() {
        return orderId + "," + productId + "," + productName + "," + quantity + "," + totalPaid + "," +
                transactionTime.format(FORMAT) + "," + firstName + "," + lastName + "," + email;
    }

    public static LocalDateTime parseTime(String s) {
        return LocalDateTime.parse(s, FORMAT);
    }
}
