package com.example;

import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing user authentication, credential validation, failure tracking, and debug logging.
 */
public class AuthService {

    private static final String SUB_TAG = "AuthService";
    private static final int MAX_FAILED_ATTEMPTS = 3;

    private final AuthLogger logger = AuthLogger.getInstance();
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Mock registered user database
    private final Map<String, String> userDatabase = new HashMap<>();
    private final Map<String, Integer> failedAttemptsMap = new HashMap<>();
    private final Map<String, Boolean> verifiedEmailMap = new HashMap<>();

    public interface AuthCallback {
        void onResult(AuthResult result);
    }

    public AuthService() {
        // Pre-populate with standard test accounts
        userDatabase.put("user@example.com", "Password123!");
        verifiedEmailMap.put("user@example.com", true);

        userDatabase.put("unverified@example.com", "Password123!");
        verifiedEmailMap.put("unverified@example.com", false);

        logger.info(SUB_TAG, "AuthService initialized with default test credentials.");
    }

    public void register(final String email, final String password, final AuthCallback callback) {
        logger.info(SUB_TAG, "Attempting registration for email: " + maskEmail(email));

        executorService.execute(new Runnable() {
            @Override
            public void run() {
                // Input validation checks
                if (isEmpty(email)) {
                    logFailure("AUTH_ERR_EMPTY_EMAIL", "Email address cannot be empty", "User submitted blank email field");
                    postResult(callback, AuthResult.failure("AUTH_ERR_EMPTY_EMAIL", "Email is required", "Validation failed: Email was empty"));
                    return;
                }

                if (!isValidEmail(email)) {
                    logFailure("AUTH_ERR_INVALID_EMAIL_FORMAT", "Invalid email address format", "Regex match failed for input: '" + email + "'");
                    postResult(callback, AuthResult.failure("AUTH_ERR_INVALID_EMAIL_FORMAT", "Invalid email format", "Validation failed: Email Regex mismatch"));
                    return;
                }

                if (isEmpty(password)) {
                    logFailure("AUTH_ERR_EMPTY_PASSWORD", "Password cannot be empty", "User submitted blank password field");
                    postResult(callback, AuthResult.failure("AUTH_ERR_EMPTY_PASSWORD", "Password is required", "Validation failed: Password was empty"));
                    return;
                }

                if (password.length() < 8) {
                    logFailure("AUTH_ERR_PASSWORD_TOO_SHORT", "Password length violation", "Password provided was " + password.length() + " chars; minimum required is 8");
                    postResult(callback, AuthResult.failure("AUTH_ERR_PASSWORD_TOO_SHORT", "Password must be at least 8 characters", "Validation failed: Minimum password length criteria not met"));
                    return;
                }

                String lowerEmail = email.trim().toLowerCase();
                if (userDatabase.containsKey(lowerEmail)) {
                    logFailure("AUTH_ERR_EMAIL_EXISTS", "Email already registered in system", "User database entry collision for: " + maskEmail(lowerEmail));
                    postResult(callback, AuthResult.failure("AUTH_ERR_EMAIL_EXISTS", "Email already registered", "Database lookup: User record exists"));
                    return;
                }

                userDatabase.put(lowerEmail, password);
                verifiedEmailMap.put(lowerEmail, true);
                failedAttemptsMap.put(lowerEmail, 0);

                logger.info(SUB_TAG, "User registration successful for: " + maskEmail(lowerEmail));
                postResult(callback, AuthResult.success("USR_" + System.currentTimeMillis(), lowerEmail));
            }
        });
    }

    public void login(final String email, final String password, final AuthCallback callback) {
        logger.info(SUB_TAG, "Initiating login request for: " + maskEmail(email));

        executorService.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    // Simulate network latency
                    Thread.sleep(300);
                } catch (InterruptedException ignored) {}

                // 1. Check for empty fields
                if (isEmpty(email)) {
                    logFailure("AUTH_ERR_EMPTY_EMAIL", "Login attempt with empty email", "Validation Error: User submitted empty email");
                    postResult(callback, AuthResult.failure("AUTH_ERR_EMPTY_EMAIL", "Email cannot be empty", "Input check failed at step 1"));
                    return;
                }

                if (isEmpty(password)) {
                    logFailure("AUTH_ERR_EMPTY_PASSWORD", "Login attempt with empty password", "Validation Error: User submitted empty password");
                    postResult(callback, AuthResult.failure("AUTH_ERR_EMPTY_PASSWORD", "Password cannot be empty", "Input check failed at step 2"));
                    return;
                }

                // 2. Format validation
                if (!isValidEmail(email)) {
                    logFailure("AUTH_ERR_INVALID_EMAIL_FORMAT", "Invalid email syntax provided", "Malformed input syntax: " + email);
                    postResult(callback, AuthResult.failure("AUTH_ERR_INVALID_EMAIL_FORMAT", "Invalid email format", "Email pattern validation failed"));
                    return;
                }

                String normalizedEmail = email.trim().toLowerCase();

                // 3. Account lockout check
                int currentFailures = failedAttemptsMap.getOrDefault(normalizedEmail, 0);
                if (currentFailures >= MAX_FAILED_ATTEMPTS) {
                    String lockDetails = String.format("Account '%s' is locked due to %d consecutive failed auth attempts. Reset required.",
                            maskEmail(normalizedEmail), currentFailures);
                    logger.error(SUB_TAG, "ACCOUNT LOCKED: Auth denied", "AUTH_ERR_ACCOUNT_LOCKED", lockDetails, null);
                    postResult(callback, AuthResult.failure("AUTH_ERR_ACCOUNT_LOCKED", "Account locked due to multiple failed attempts", lockDetails));
                    return;
                }

                // 4. User existence check
                if (!userDatabase.containsKey(normalizedEmail)) {
                    currentFailures++;
                    failedAttemptsMap.put(normalizedEmail, currentFailures);

                    String failDetails = String.format("User record not found in database. Failed attempt count: %d/%d. Provided email: %s",
                            currentFailures, MAX_FAILED_ATTEMPTS, maskEmail(normalizedEmail));
                    logger.warn(SUB_TAG, "Login Failed: User not found", "AUTH_ERR_USER_NOT_FOUND", failDetails);

                    postResult(callback, AuthResult.failure("AUTH_ERR_USER_NOT_FOUND", "Invalid email or password", failDetails));
                    return;
                }

                // 5. Password matching
                String storedPassword = userDatabase.get(normalizedEmail);
                if (!storedPassword.equals(password)) {
                    currentFailures++;
                    failedAttemptsMap.put(normalizedEmail, currentFailures);

                    String detailMessage = String.format("Password mismatch for '%s'. Incorrect credentials. Failed attempt count: %d/%d",
                            maskEmail(normalizedEmail), currentFailures, MAX_FAILED_ATTEMPTS);

                    logger.warn(SUB_TAG, "Login Failed: Password mismatch", "AUTH_ERR_INVALID_PASSWORD", detailMessage);

                    if (currentFailures >= MAX_FAILED_ATTEMPTS) {
                        logger.error(SUB_TAG, "SECURITY ALERT: Account threshold reached!", "AUTH_ERR_ACCOUNT_LOCKED",
                                "Account locked automatically after 3 unsuccessful attempts.", new SecurityException("Too many invalid auth attempts"));
                    }

                    postResult(callback, AuthResult.failure("AUTH_ERR_INVALID_PASSWORD", "Invalid email or password", detailMessage));
                    return;
                }

                // 6. Email verification status check
                Boolean isVerified = verifiedEmailMap.get(normalizedEmail);
                if (isVerified != null && !isVerified) {
                    String unverifiedDetails = "User authenticated successfully, but account email verification is pending.";
                    logger.warn(SUB_TAG, "Login Denied: Unverified Email", "AUTH_ERR_EMAIL_NOT_VERIFIED", unverifiedDetails);
                    postResult(callback, AuthResult.failure("AUTH_ERR_EMAIL_NOT_VERIFIED", "Email address not verified", unverifiedDetails));
                    return;
                }

                // Success - Reset failure counter
                failedAttemptsMap.put(normalizedEmail, 0);
                logger.info(SUB_TAG, "Authentication SUCCESSFUL for user: " + maskEmail(normalizedEmail));

                postResult(callback, AuthResult.success("USR_" + Math.abs(normalizedEmail.hashCode()), normalizedEmail));
            }
        });
    }

    private void logFailure(String errorCode, String message, String details) {
        logger.warn(SUB_TAG, message, errorCode, details);
    }

    private void postResult(final AuthCallback callback, final AuthResult result) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                callback.onResult(result);
            }
        });
    }

    private boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    private boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int atIdx = email.indexOf("@");
        if (atIdx <= 2) return "***" + email.substring(atIdx);
        return email.substring(0, 2) + "***" + email.substring(atIdx);
    }
}
