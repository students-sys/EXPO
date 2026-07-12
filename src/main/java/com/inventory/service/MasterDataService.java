package com.inventory.service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import com.inventory.util.DataPaths;
import com.inventory.util.JsonDataUtil;

/**
 * Data master Kategori dan Pemasok (Manufacturer) yang dipakai untuk mengisi
 * pilihan pada form Produk. Disimpan terpisah dari katalog produk supaya
 * kategori/pemasok baru bisa didaftarkan lebih dulu sebelum dipakai.
 */
public final class MasterDataService {

    // PENTING: konstanta path/header harus dideklarasikan sebelum INSTANCE (lihat catatan di UserService).
    private static final Path CATEGORY_FILE = DataPaths.dataFile("categories.json");
    private static final Path MANUFACTURER_FILE = DataPaths.dataFile("manufacturers.json");
    private static final String HEADER = "name";
    private static final MasterDataService INSTANCE = new MasterDataService();

    private final List<String> categories = new ArrayList<>();
    private final List<String> manufacturers = new ArrayList<>();

    private MasterDataService() {
        load();
    }

    public static MasterDataService getInstance() {
        return INSTANCE;
    }

    private void load() {
        JsonDataUtil.ensureDataFile(CATEGORY_FILE, DataPaths.dataFile(CATEGORY_FILE.getFileName().toString().replace(".json", ".csv")));
        List<String> catLines = JsonDataUtil.readDataLines(CATEGORY_FILE);
        if (catLines.isEmpty()) {
            categories.addAll(List.of("Bakso", "Kentang", "Es Krim", "Nugget", "Sosis", "Sayuran Beku"));
            saveCategories();
        } else {
            for (String line : catLines) {
                if (!line.isBlank()) {
                    categories.add(line);
                }
            }
        }

        JsonDataUtil.ensureDataFile(MANUFACTURER_FILE, DataPaths.dataFile(MANUFACTURER_FILE.getFileName().toString().replace(".json", ".csv")));
        List<String> manLines = JsonDataUtil.readDataLines(MANUFACTURER_FILE);
        if (manLines.isEmpty()) {
            manufacturers.addAll(List.of("Bakso Jaya", "FarmFries", "Creamy", "Ayam Segar"));
            saveManufacturers();
        } else {
            for (String line : manLines) {
                if (!line.isBlank()) {
                    manufacturers.add(line);
                }
            }
        }
    }

    private void saveCategories() {
        JsonDataUtil.writeDataLines(CATEGORY_FILE, HEADER, categories);
    }

    private void saveManufacturers() {
        JsonDataUtil.writeDataLines(MANUFACTURER_FILE, HEADER, manufacturers);
    }

    public List<String> getCategories() {
        return new ArrayList<>(new TreeSet<>(categories));
    }

    public List<String> getManufacturers() {
        return new ArrayList<>(new TreeSet<>(manufacturers));
    }

    public boolean addCategory(String name) {
        if (name == null || name.isBlank() || categories.contains(name)) {
            return false;
        }
        categories.add(name);
        saveCategories();
        return true;
    }

    public boolean renameCategory(String oldName, String newName) {
        int idx = categories.indexOf(oldName);
        if (idx < 0 || newName == null || newName.isBlank()) {
            return false;
        }
        categories.set(idx, newName);
        saveCategories();
        return true;
    }

    public boolean deleteCategory(String name) {
        boolean removed = categories.remove(name);
        if (removed) {
            saveCategories();
        }
        return removed;
    }

    public boolean addManufacturer(String name) {
        if (name == null || name.isBlank() || manufacturers.contains(name)) {
            return false;
        }
        manufacturers.add(name);
        saveManufacturers();
        return true;
    }

    public boolean renameManufacturer(String oldName, String newName) {
        int idx = manufacturers.indexOf(oldName);
        if (idx < 0 || newName == null || newName.isBlank()) {
            return false;
        }
        manufacturers.set(idx, newName);
        saveManufacturers();
        return true;
    }

    public boolean deleteManufacturer(String name) {
        boolean removed = manufacturers.remove(name);
        if (removed) {
            saveManufacturers();
        }
        return removed;
    }
}
