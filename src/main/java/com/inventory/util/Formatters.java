package com.inventory.util;

import java.util.Locale;

/**
 * Formatter angka mata uang Rupiah. Locale Indonesia ("id","ID") dipaksa
 * secara eksplisit agar tanda pemisah ribuan selalu titik (mis. Rp 30.000)
 * tidak peduli locale bawaan sistem operasi tempat aplikasi dijalankan.
 */
public final class Formatters {

    private static final Locale ID_LOCALE = new Locale("id", "ID");

    private Formatters() {
    }

    public static String rupiah(double value) {
        return String.format(ID_LOCALE, "Rp %,.0f", value);
    }

    public static String number(double value) {
        return String.format(ID_LOCALE, "%,.0f", value);
    }

    /** Persentase 1 angka di belakang koma, mis. "24,5%". */
    public static String percent(double value) {
        return String.format(ID_LOCALE, "%.1f%%", value);
    }

    public static Locale localeId() {
        return ID_LOCALE;
    }
}
