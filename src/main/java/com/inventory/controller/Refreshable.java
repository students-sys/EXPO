package com.inventory.controller;

/**
 * Diimplementasikan oleh setiap controller halaman konten (Beranda, Produk,
 * dst.) supaya {@link MainController} dapat memberi tahu bahwa halaman baru
 * saja ditampilkan dan perlu memuat/menyegarkan data terbaru dari service.
 */
public interface Refreshable {
    void init();
}
