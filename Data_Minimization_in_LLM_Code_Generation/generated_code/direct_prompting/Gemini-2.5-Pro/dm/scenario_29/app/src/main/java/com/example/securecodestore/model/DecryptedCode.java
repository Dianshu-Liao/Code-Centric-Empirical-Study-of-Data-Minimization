package com.example.securecodestore.model;

/**
 * A simple POJO to hold decrypted data for the UI layer.
 * This prevents passing around database entities or cryptographic objects
 * in the UI code, promoting better separation of concerns.
 */
public class DecryptedCode {
    public final int id;
    public final String serviceName;
    public final String code;
    public final long expiryTimestamp;

    public DecryptedCode(int id, String serviceName, String code, long expiryTimestamp) {
        this.id = id;
        this.serviceName = serviceName;
        this.code = code;
        this.expiryTimestamp = expiryTimestamp;
    }
}
