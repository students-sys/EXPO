package com.inventory.service;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.inventory.model.Product;
import com.inventory.util.DataPaths;
import com.inventory.util.JsonDataUtil;

/**
 * UC02/UC04/UC05: pengelolaan katalog barang. Sesuai kekangan SRS 2.4.c dan SDD
 * 1.3, seluruh katalog inventaris disimpan di memori menggunakan ArrayList
 * selama aplikasi berjalan, dan dipersist ke data/products.csv.
 */
public final class ProductService {

    // PENTING: FILE_PATH/HEADER harus dideklarasikan sebelum INSTANCE (lihat catatan di UserService).
    private static final Path FILE_PATH = DataPaths.dataFile("products.json");
    private static final String HEADER = "id,upc,productName,retailPrice,quantityInStock,manufacturer,category,expiryDate";
    private static final ProductService INSTANCE = new ProductService();

    /**
     * Syarat SRS/SDD: katalog inventaris WAJIB memakai ArrayList.
     */
    private final ArrayList<Product> products = new ArrayList<>();

    private ProductService() {
        load();
    }

    public static ProductService getInstance() {
        return INSTANCE;
    }

    private void load() {
        JsonDataUtil.ensureDataFile(FILE_PATH, DataPaths.dataFile(FILE_PATH.getFileName().toString().replace(".json", ".csv")));
        List<String> lines = JsonDataUtil.readDataLines(FILE_PATH);
        if (lines.isEmpty()) {
            seedDefaults();
            save();
            return;
        }
        for (String line : lines) {
            String[] p = JsonDataUtil.split(line);
            if (p.length < 8) {
                continue;
            }
            try {
                int id = Integer.parseInt(p[0]);
                String upc = p[1];
                String name = p[2];
                double price = Double.parseDouble(p[3]);
                int qty = Integer.parseInt(p[4]);
                String manufacturer = p[5];
                String category = p[6];
                LocalDate expiry = p[7].isBlank() ? null : LocalDate.parse(p[7]);
                products.add(new Product(id, upc, name, price, qty, manufacturer, category, expiry));
            } catch (Exception ignored) {
                // baris rusak/tidak valid dilewati agar aplikasi tetap berjalan
            }
        }
    }

    private void seedDefaults() {
        LocalDate today = LocalDate.now();
        products.add(new Product(1, "8991001", "Bakso Ikan Beku", 18000, 40, "Bakso Jaya", "Bakso", today.plusDays(45)));
        products.add(new Product(2, "8991002", "Kentang Goreng Beku", 22000, 25, "FarmFries", "Kentang", today.plusDays(10)));
        products.add(new Product(3, "8991003", "Es Krim Vanila 1L", 26000, 15, "Creamy", "Es Krim", today.plusDays(120)));
        products.add(new Product(4, "8991004", "Nugget Ayam 500gr", 24000, 30, "Ayam Segar", "Nugget", today.plusDays(5)));
        products.add(new Product(5, "8991005", "Sosis Sapi Premium", 28000, 20, "Bakso Jaya", "Sosis", today.minusDays(2)));
    }

    public void save() {
        List<String> rows = new ArrayList<>();
        for (Product p : products) {
            rows.add(p.toCsvRow());
        }
        JsonDataUtil.writeDataLines(FILE_PATH, HEADER, rows);
    }

    public List<Product> getAll() {
        List<Product> copy = new ArrayList<>(products);
        copy.sort(Comparator.comparingInt(Product::getId));
        return copy;
    }

    public Optional<Product> findById(int id) {
        return products.stream().filter(p -> p.getId() == id).findFirst();
    }

    public int nextId() {
        return products.stream().mapToInt(Product::getId).max().orElse(0) + 1;
    }

    /**
     * R02.1/R02.2: menyimpan objek data baru ke ArrayList lalu ke CSV.
     */
    public void addProduct(Product product) {
        products.add(product);
        save();
    }

    public boolean updateProduct(Product edited) {
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getId() == edited.getId()) {
                products.set(i, edited);
                save();
                return true;
            }
        }
        return false;
    }

    public boolean deleteProduct(int id) {
        boolean removed = products.removeIf(p -> p.getId() == id);
        if (removed) {
            save();
        }
        return removed;
    }

    /**
     * R05.1/R05.2: iterasi ArrayList untuk mendeteksi barang yang
     * mendekati/lewat kadaluarsa.
     */
    public List<Product> getNearExpiryProducts() {
        List<Product> result = new ArrayList<>();
        for (Product p : products) {
            if (p.isNearExpiry()) {
                result.add(p);
            }
        }
        result.sort(Comparator.comparing(Product::getExpiryDate, Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    public double totalStockValue() {
        double total = 0;
        for (Product p : products) {
            total += p.getRetailPrice() * p.getQuantityInStock();
        }
        return total;
    }

    /**
     * Nilai barang yang sudah lewat tanggal kadaluarsa pada bulan/tahun
     * tertentu (untuk laporan, R08.2).
     */
    public double expiredLossValueForMonth(int year, int month) {
        double total = 0;
        LocalDate today = LocalDate.now();
        for (Product p : products) {
            LocalDate exp = p.getExpiryDate();
            if (exp != null && exp.getYear() == year && exp.getMonthValue() == month && exp.isBefore(today)) {
                total += p.getRetailPrice() * p.getQuantityInStock();
            }
        }
        return total;
    }
}
