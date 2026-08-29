package com.example.securesession.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.securesession.security.CryptoManager;
import com.example.securesession.security.PasswordHasher;
import com.example.securesession.session.User;

/**
 * Persists locally-registered users inside an Android Keystore-backed
 * EncryptedSharedPreferences file. Only salted PBKDF2 password hashes are
 * stored — never the plaintext password.
 *
 * <p>This demo supports a single local account for clarity, but the key scheme
 * ({@code user_<username>_*}) allows extending to multiple users trivially.
 */
public final class UserRepository {

    private static final String STORE_NAME = "secure_users_store";

    private static final String KEY_PREFIX = "user_";
    private static final String SUFFIX_HASH = "_hash";
    private static final String SUFFIX_SALT = "_salt";
    private static final String SUFFIX_ITER = "_iter";

    private final SharedPreferences prefs;

    public UserRepository(Context context) {
        this.prefs = CryptoManager.openEncrypted(context, STORE_NAME);
    }

    public boolean userExists(String username) {
        return prefs.contains(KEY_PREFIX + username + SUFFIX_HASH);
    }

    /**
     * Registers a new user. Returns {@code false} if the username is taken.
     * The plaintext password is hashed and wiped; it is never persisted.
     */
    public boolean register(String username, char[] password) {
        if (userExists(username)) {
            return false;
        }
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash(password, salt);

        prefs.edit()
                .putString(KEY_PREFIX + username + SUFFIX_HASH, hash)
                .putString(KEY_PREFIX + username + SUFFIX_SALT, salt)
                .putInt(KEY_PREFIX + username + SUFFIX_ITER, PasswordHasher.iterations())
                .apply();
        return true;
    }

    /**
     * Verifies credentials in constant time. Returns {@code true} on success.
     */
    public boolean verifyCredentials(String username, char[] password) {
        User user = findUser(username);
        if (user == null) {
            // Run a dummy hash to keep timing roughly uniform for unknown users.
            PasswordHasher.hash(password, PasswordHasher.newSalt());
            return false;
        }
        return PasswordHasher.verify(password, user.getSalt(), user.getPasswordHash());
    }

    private User findUser(String username) {
        String hash = prefs.getString(KEY_PREFIX + username + SUFFIX_HASH, null);
        String salt = prefs.getString(KEY_PREFIX + username + SUFFIX_SALT, null);
        int iter = prefs.getInt(KEY_PREFIX + username + SUFFIX_ITER, 0);
        if (hash == null || salt == null) {
            return null;
        }
        return new User(username, hash, salt, iter);
    }
}
