package com.inventory.util;

import com.inventory.model.Role;
import com.inventory.model.User;

/**
 * Menyimpan sesi pengguna yang sedang login (username & peran) selama
 * aplikasi berjalan, supaya setiap controller dapat membedakan hak akses
 * Staff/Owner tanpa perlu mengoper parameter di setiap perpindahan layar.
 */
public final class Session {

    private static User currentUser;

    private Session() {
    }

    public static void login(User user) {
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static String getUsername() {
        return currentUser == null ? "Guest" : currentUser.getUsername();
    }

    public static Role getRole() {
        return currentUser == null ? Role.STAF : currentUser.getRole();
    }

    public static boolean isOwner() {
        return currentUser != null && currentUser.isOwner();
    }
}
