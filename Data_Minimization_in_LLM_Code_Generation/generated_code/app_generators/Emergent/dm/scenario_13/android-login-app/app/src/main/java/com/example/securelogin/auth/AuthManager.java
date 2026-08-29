package com.example.securelogin.auth;

import android.content.Context;
import android.util.Patterns;

import com.example.securelogin.crypto.CryptoManager;
import com.example.securelogin.crypto.PasswordHasher;
import com.example.securelogin.data.SessionManager;
import com.example.securelogin.data.UserRepository;
import com.example.securelogin.util.SecureLog;
import com.example.securelogin.util.SecureLog.AuthFailureReason;

/**
 * Coordinates local email/password authentication.
 *
 * On every failure path it emits a debug-only, non-sensitive reason code via
 * {@link SecureLog#authFailure} — satisfying the "debugging logs for
 * authentication failures" requirement without logging any PII or credentials.
 */
public final class AuthManager {

    private final UserRepository repository;
    private final SessionManager sessionManager;

    public AuthManager(Context context) {
        this.repository = new UserRepository(context);
        this.sessionManager = new SessionManager(context);
    }

    /** Registers a new account. Password is received as a char[] and wiped after use. */
    public AuthResult register(String email, char[] password) {
        String normalizedEmail = normalize(email);

        if (isBlank(normalizedEmail) || password == null || password.length == 0) {
            SecureLog.authFailure(AuthFailureReason.EMPTY_INPUT);
            PasswordHasher.wipe(password);
            return AuthResult.EMPTY_INPUT;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            SecureLog.authFailure(AuthFailureReason.MALFORMED_EMAIL);
            PasswordHasher.wipe(password);
            return AuthResult.MALFORMED_EMAIL;
        }

        try {
            byte[] salt = PasswordHasher.newSalt();
            byte[] hash = PasswordHasher.hash(password, salt);
            boolean created = repository.createUser(normalizedEmail, salt, hash);
            return created ? AuthResult.SUCCESS : AuthResult.ACCOUNT_EXISTS;
        } catch (Exception e) {
            SecureLog.authFailure(AuthFailureReason.HASHING_ERROR);
            return AuthResult.FAILURE;
        } finally {
            PasswordHasher.wipe(password);
        }
    }

    /** Verifies credentials and, on success, starts a short-lived session. */
    public AuthResult login(String email, char[] password) {
        String normalizedEmail = normalize(email);

        if (isBlank(normalizedEmail) || password == null || password.length == 0) {
            SecureLog.authFailure(AuthFailureReason.EMPTY_INPUT);
            PasswordHasher.wipe(password);
            return AuthResult.EMPTY_INPUT;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            SecureLog.authFailure(AuthFailureReason.MALFORMED_EMAIL);
            PasswordHasher.wipe(password);
            return AuthResult.MALFORMED_EMAIL;
        }

        try {
            UserRepository.Credential credential = repository.findCredential(normalizedEmail);
            if (credential == null) {
                SecureLog.authFailure(AuthFailureReason.UNKNOWN_ACCOUNT);
                return AuthResult.FAILURE; // Uniform result to callers (no account enumeration).
            }

            byte[] candidate = PasswordHasher.hash(password, credential.salt);
            if (!PasswordHasher.matches(candidate, credential.passwordHash)) {
                SecureLog.authFailure(AuthFailureReason.WRONG_PASSWORD);
                return AuthResult.FAILURE;
            }

            sessionManager.startSession();
            return AuthResult.SUCCESS;
        } catch (Exception e) {
            SecureLog.authFailure(AuthFailureReason.DECRYPTION_ERROR);
            return AuthResult.FAILURE;
        } finally {
            PasswordHasher.wipe(password);
        }
    }

    public boolean hasValidSession() {
        boolean valid = sessionManager.isSessionValid();
        if (!valid) {
            SecureLog.authFailure(AuthFailureReason.SESSION_EXPIRED);
        }
        return valid;
    }

    /** Logout: clears session only (credentials remain for future sign-in). */
    public void logout() {
        sessionManager.clear();
    }

    /**
     * Full credential reset / account deletion: clears session, wipes all local
     * credential rows, and invalidates the keystore key so residual ciphertext
     * cannot be recovered.
     */
    public void resetAllCredentials() {
        sessionManager.clear();
        repository.wipeAll();
        CryptoManager.deleteKey();
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }
}
