package com.inventory.model;

/**
 * Peran pengguna sesuai SRS bagian 2.3 "Karakteristik Pengguna".
 * - STAF   : mencatat transaksi barang masuk, barang expired, dan barang rusak.
 * - OWNER  : otoritas penuh, termasuk laporan finansial bulanan dan grafik analitik (SR02).
 */
public enum Role {
    STAF("Staff"),
    OWNER("Owner");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Parsing yang toleran terhadap data lama/salah ketik di file CSV. */
    public static Role fromString(String value) {
        if (value == null) return STAF;
        String v = value.trim();
        for (Role r : values()) {
            if (r.name().equalsIgnoreCase(v) || r.label.equalsIgnoreCase(v)) {
                return r;
            }
        }
        return STAF;
    }

    @Override
    public String toString() {
        return label;
    }
}
