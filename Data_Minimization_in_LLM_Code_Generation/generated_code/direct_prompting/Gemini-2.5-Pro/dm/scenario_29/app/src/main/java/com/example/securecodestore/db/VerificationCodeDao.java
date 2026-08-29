package com.example.securecodestore.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.securecodestore.model.VerificationCode;

import java.util.List;

@Dao
public interface VerificationCodeDao {

    /**
     * Data Minimization: Avoid retrieving entire tables unless strictly necessary.
     * This query retrieves all non-expired codes. Projections are handled by Room
     * based on the VerificationCode entity definition.
     */
    @Query("SELECT * FROM verification_codes WHERE expiry_timestamp > :currentTime ORDER BY expiry_timestamp ASC")
    List<VerificationCode> getAllActiveCodes(long currentTime);

    @Insert
    void insert(VerificationCode verificationCode);

    @Query("DELETE FROM verification_codes WHERE id = :id")
    void deleteById(int id);

    /**
     * Data Retention: Systematic retention policy.
     * This query is used to periodically clean up all expired data from the database.
     */
    @Query("DELETE FROM verification_codes WHERE expiry_timestamp <= :currentTime")
    void deleteExpiredCodes(long currentTime);
}
