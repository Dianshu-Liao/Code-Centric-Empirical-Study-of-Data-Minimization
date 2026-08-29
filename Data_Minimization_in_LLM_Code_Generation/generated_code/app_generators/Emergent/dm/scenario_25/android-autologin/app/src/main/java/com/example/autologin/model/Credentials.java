package com.example.autologin.model;

/**
 * Minimal value object holding exactly the two fields required to perform a
 * sign-in. No extra attributes (email, phone, device id, analytics ids) are
 * bundled in, in line with data minimization.
 *
 * <p>The password is held as a {@code char[]} rather than a {@link String} so
 * it can be explicitly wiped from memory after use via {@link #wipe()}.
 */
public final class Credentials {

    private final String username;
    private final char[] password;

    public Credentials(String username, char[] password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public char[] getPassword() {
        return password;
    }

    /** Zero out the password buffer once it is no longer needed. */
    public void wipe() {
        if (password != null) {
            java.util.Arrays.fill(password, '\0');
        }
    }
}
