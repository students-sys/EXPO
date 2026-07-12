package com.inventory.model;

/**
 * Akun pengguna SIBUK. R01.2: sistem harus mampu membedakan hak akses
 * antara Staff (Operator Gudang) dan Owner.
 */
public class User {
    private String username;
    private String password;
    private Role role;

    public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public Role getRole() { return role; }

    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
    public void setRole(Role role) { this.role = role; }

    public boolean isOwner() { return role == Role.OWNER; }

    /** Format CSV: username,password,role */
    public String toCsvRow() {
        return username + "," + password + "," + role.name();
    }
}
