package com.inventory.service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.inventory.model.Role;
import com.inventory.model.User;
import com.inventory.util.DataPaths;
import com.inventory.util.JsonDataUtil;

/**
 * UC01 Otentikasi Login. Daftar akun disimpan di dalam ArrayList di memori dan
 * dipersist ke data/users.csv.
 */
public final class UserService {

    // PENTING: FILE_PATH/HEADER harus dideklarasikan sebelum INSTANCE, karena
    // inisialisasi field statis di Java berjalan sesuai urutan teks - INSTANCE
    // memanggil konstruktor (yang membaca FILE_PATH) saat baris ini dieksekusi.
    private static final Path FILE_PATH = DataPaths.dataFile("users.json");
    private static final String HEADER = "username,password,role";
    private static final UserService INSTANCE = new UserService();

    private final ArrayList<User> users = new ArrayList<>();

    private UserService() {
        load();
    }

    public static UserService getInstance() {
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
            if (p.length < 3) {
                continue;
            }
            users.add(new User(p[0], p[1], Role.fromString(p[2])));
        }
    }

    private void seedDefaults() {
        users.add(new User("staf", "staf123", Role.STAF));
        users.add(new User("owner", "owner123", Role.OWNER));
    }

    public void save() {
        List<String> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(u.toCsvRow());
        }
        JsonDataUtil.writeDataLines(FILE_PATH, HEADER, rows);
    }

    /**
     * R01.1 / R01.2: validasi kredensial dan pengembalian peran pengguna.
     */
    public Optional<User> authenticate(String username, String password) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username) && u.getPassword().equals(password)) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
    }

    public List<User> getAll() {
        return new ArrayList<>(users);
    }

    public boolean usernameExists(String username) {
        return users.stream().anyMatch(u -> u.getUsername().equalsIgnoreCase(username));
    }

    public void addUser(User user) {
        users.add(user);
        save();
    }
}
