package com.example;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertAccount(Account account);

    @Update
    void updateAccount(Account account);

    @Delete
    void deleteAccount(Account account);

    @Query("SELECT * FROM account_info ORDER BY id DESC")
    LiveData<List<Account>> getAllAccounts();

    @Query("SELECT * FROM account_info WHERE id = :accountId LIMIT 1")
    Account getAccountById(int accountId);

    @Query("DELETE FROM account_info")
    void deleteAllAccounts();
}
