package com.inventory.util;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Util penyimpanan berbasis JSON untuk data aplikasi. Format yang
 * dibaca/ditulis adalah array JSON berisi string baris, sehingga alur service
 * yang lama tetap bisa dipakai tanpa mengubah seluruh model bisnis.
 */
public final class JsonDataUtil {

    private JsonDataUtil() {
    }

    public static void ensureDataFile(Path targetPath, Path legacyPath) {
        if (Files.exists(targetPath)) {
            return;
        }
        if (!Files.exists(legacyPath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(legacyPath, StandardCharsets.UTF_8);
            if (targetPath.getParent() != null) {
                Files.createDirectories(targetPath.getParent());
            }
            Files.writeString(targetPath, toJsonArray(lines), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal migrasi berkas data: " + legacyPath + " -> " + targetPath, e);
        }
    }

    /**
     * Membaca seluruh baris data dari berkas JSON atau CSV. Baris pertama
     * (header) dilewati.
     */
    public static List<String> readDataLines(Path path) {
        List<String> result = new ArrayList<>();
        if (!Files.exists(path)) {
            return result;
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8).trim();
            if (content.startsWith("[")) {
                List<String> values = parseJsonStringArray(content);
                for (int i = 1; i < values.size(); i++) {
                    String line = values.get(i);
                    if (line != null && !line.isBlank()) {
                        result.add(line);
                    }
                }
                return result;
            }

            List<String> all = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (int i = 1; i < all.size(); i++) {
                String line = all.get(i);
                if (line != null && !line.isBlank()) {
                    result.add(line);
                }
            }
            return result;
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal membaca berkas data: " + path, e);
        }
    }

    /**
     * Menulis header + baris data ke file JSON, membuat folder induk bila
     * perlu.
     */
    public static void writeDataLines(Path path, String header, List<String> rows) {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            List<String> out = new ArrayList<>();
            out.add(header);
            out.addAll(rows);
            Files.writeString(path, toJsonArray(out), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menulis berkas data: " + path, e);
        }
    }

    private static List<String> parseJsonStringArray(String content) {
        List<String> values = new ArrayList<>();
        if (content.equals("[]")) {
            return values;
        }
        String body = content.substring(1, content.length() - 1).trim();
        if (body.isEmpty()) {
            return values;
        }
        int index = 0;
        while (index < body.length()) {
            while (index < body.length() && Character.isWhitespace(body.charAt(index))) {
                index++;
            }
            if (index >= body.length()) {
                break;
            }
            if (body.charAt(index) != '"') {
                index++;
                continue;
            }
            StringBuilder builder = new StringBuilder();
            boolean escaped = false;
            for (int i = index + 1; i < body.length(); i++) {
                char c = body.charAt(i);
                if (escaped) {
                    builder.append(c);
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    values.add(builder.toString());
                    index = i + 1;
                    break;
                } else {
                    builder.append(c);
                }
            }
            while (index < body.length() && (body.charAt(index) == ',' || Character.isWhitespace(body.charAt(index)))) {
                index++;
            }
        }
        return values;
    }

    private static String toJsonArray(List<String> values) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append('"').append(escapeJson(values.get(i))).append('"');
        }
        builder.append("]");
        return builder.toString();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Pemisahan kolom sederhana (field tidak mengandung koma karena sudah
     * disanitasi saat input).
     */
    public static String[] split(String line) {
        return line.split(",", -1);
    }

    /**
     * Menghilangkan koma/baris-baru dari teks bebas agar struktur kolom CSV
     * tidak rusak.
     */
    public static String sanitize(String field) {
        if (field == null) {
            return "";
        }
        return field.replace(",", " ").replace("\n", " ").replace("\r", " ").trim();
    }

    public static double parseDoubleSafe(String s, double fallback) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}
