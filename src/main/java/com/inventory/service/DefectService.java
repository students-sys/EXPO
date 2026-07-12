package com.inventory.service;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.inventory.model.DefectLog;
import com.inventory.util.DataPaths;
import com.inventory.util.JsonDataUtil;

/**
 * UC06 Pencatatan Barang Rusak. R06.2: mencatat pengurangan stok akibat
 * kerusakan ke dalam log kerugian (defect log) yang terpisah dari transaksi
 * penjualan, agar kalkulasi laba-rugi akhir bulan (UC08) akurat.
 */
public final class DefectService {

    // PENTING: FILE_PATH/HEADER harus dideklarasikan sebelum INSTANCE (lihat catatan di UserService).
    private static final Path FILE_PATH = DataPaths.dataFile("defects.json");
    private static final String HEADER = "id,productId,productName,quantity,keterangan,tanggal,nilaiKerugian";
    private static final DefectService INSTANCE = new DefectService();

    private final ArrayList<DefectLog> defects = new ArrayList<>();

    private DefectService() {
        load();
    }

    public static DefectService getInstance() {
        return INSTANCE;
    }

    private void load() {
        JsonDataUtil.ensureDataFile(FILE_PATH, DataPaths.dataFile(FILE_PATH.getFileName().toString().replace(".json", ".csv")));
        List<String> lines = JsonDataUtil.readDataLines(FILE_PATH);
        for (String line : lines) {
            String[] p = JsonDataUtil.split(line);
            if (p.length < 7) {
                continue;
            }
            try {
                defects.add(new DefectLog(Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2],
                        Integer.parseInt(p[3]), p[4], LocalDate.parse(p[5]), Double.parseDouble(p[6])));
            } catch (Exception ignored) {
                // baris rusak dilewati
            }
        }
    }

    public void save() {
        List<String> rows = new ArrayList<>();
        for (DefectLog d : defects) {
            rows.add(d.toCsvRow());
        }
        JsonDataUtil.writeDataLines(FILE_PATH, HEADER, rows);
    }

    public void addDefect(DefectLog log) {
        defects.add(log);
        save();
    }

    public List<DefectLog> getAll() {
        List<DefectLog> copy = new ArrayList<>(defects);
        copy.sort(Comparator.comparing(DefectLog::getTanggal).reversed());
        return copy;
    }

    public int nextId() {
        return defects.stream().mapToInt(DefectLog::getId).max().orElse(0) + 1;
    }

    public List<DefectLog> getForMonth(int year, int month) {
        List<DefectLog> result = new ArrayList<>();
        for (DefectLog d : defects) {
            if (d.getTanggal().getYear() == year && d.getTanggal().getMonthValue() == month) {
                result.add(d);
            }
        }
        return result;
    }

    /**
     * R08.2: total kerugian barang rusak untuk satu periode bulan.
     */
    public double totalLossForMonth(int year, int month) {
        double total = 0;
        for (DefectLog d : getForMonth(year, month)) {
            total += d.getNilaiKerugian();
        }
        return total;
    }
}
