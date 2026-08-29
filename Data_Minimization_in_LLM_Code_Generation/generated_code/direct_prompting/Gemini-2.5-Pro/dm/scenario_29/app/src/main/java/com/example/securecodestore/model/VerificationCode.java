package com.example.securecodestore.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Data Minimization: For app-local databases, explicitly specify required columns.
 * This entity class defines the minimal data structure needed to store an encrypted code.
 * The actual verification code is never stored in plaintext.
 */
@Entity(tableName = "verification_codes")
public class VerificationCode {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "service_name")
    public String serviceName;

    /**
     * Cryptography: Encrypt sensitive data at rest.
     * This field stores the AES-GCM encrypted verification code.
     */
    @ColumnInfo(name = "encrypted_code", typeAffinity = ColumnInfo.BLOB)
    public byte[] encryptedCode;

    /**
     * Cryptography: Proper IV/nonce management.
     * This field stores the Initialization Vector (IV) used for encryption.
     * A unique IV must be used for each encryption operation with the same key.
     */
    @ColumnInfo(name = "iv", typeAffinity = ColumnInfo.BLOB)
    public byte[] iv;

    /**
     * Data Retention: Implement time-based expiry for all locally stored sensitive data.
     * This timestamp is used to automatically purge expired codes.
     */
    @ColumnInfo(name = "expiry_timestamp")
    public long expiryTimestamp;
}
