package com.inventory.controller;

/**
 * Jembatan navigasi ringan supaya controller halaman konten (mis. tombol
 * "aksi cepat" di Beranda) dapat berpindah halaman lewat {@link MainController}
 * tanpa perlu setiap controller saling menyimpan referensi satu sama lain.
 */
public final class Navigator {

    private static MainController current;

    private Navigator() {
    }

    static void register(MainController controller) {
        current = controller;
    }

    public static void toHome() {
        if (current != null) current.showHome();
    }

    public static void toProducts() {
        if (current != null) current.showProducts();
    }

    public static void toTransactions() {
        if (current != null) current.showTransactions();
    }

    public static void toDefects() {
        if (current != null) current.showDefects();
    }

    public static void toReport() {
        if (current != null) current.showReport();
    }
}
