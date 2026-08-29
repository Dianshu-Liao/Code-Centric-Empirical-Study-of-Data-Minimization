package com.example.otpstore;

import com.example.otpstore.model.VerificationCode;
import com.example.otpstore.store.OtpStore;
import com.example.otpstore.util.CodeGenerator;

/**
 * High-level façade for the login verification flow.
 *
 * Coordinates code generation, temporary storage and verification while
 * hiding the underlying {@link OtpStore} from the UI layer.
 */
public final class OtpManager {

    /** Default number of digits per generated code. */
    public static final int DEFAULT_CODE_LENGTH = 6;

    /** Default validity window: 5 minutes. */
    public static final long DEFAULT_TTL_MILLIS = 5 * 60 * 1000L;

    private final OtpStore store;
    private final int codeLength;
    private final long ttlMillis;

    public OtpManager() {
        this(OtpStore.getInstance(), DEFAULT_CODE_LENGTH, DEFAULT_TTL_MILLIS);
    }

    public OtpManager(OtpStore store, int codeLength, long ttlMillis) {
        this.store = store;
        this.codeLength = codeLength;
        this.ttlMillis = ttlMillis;
    }

    /**
     * Generates a fresh code for the identifier, stores it temporarily and
     * returns it. In a production app the code would be delivered out-of-band
     * (SMS / email) rather than returned to the caller.
     *
     * @param identifier phone number or email starting the login flow
     * @return the freshly generated verification code
     */
    public VerificationCode issueCode(String identifier) {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new IllegalArgumentException("identifier must not be empty");
        }
        String normalized = identifier.trim();
        long now = System.currentTimeMillis();

        VerificationCode code = new VerificationCode(
                normalized,
                CodeGenerator.generateNumericCode(codeLength),
                now,
                now + ttlMillis);

        store.put(code);
        return code;
    }

    /**
     * Verifies a user-submitted code. A successful verification consumes the
     * stored code so it cannot be replayed.
     */
    public boolean verifyCode(String identifier, String submittedCode) {
        if (identifier == null) {
            return false;
        }
        return store.verify(identifier.trim(), submittedCode, System.currentTimeMillis());
    }

    /**
     * @return the currently active code for the identifier, or null.
     */
    public VerificationCode peek(String identifier) {
        if (identifier == null) {
            return null;
        }
        return store.get(identifier.trim(), System.currentTimeMillis());
    }

    public void invalidate(String identifier) {
        if (identifier != null) {
            store.invalidate(identifier.trim());
        }
    }

    public long getTtlMillis() {
        return ttlMillis;
    }
}
