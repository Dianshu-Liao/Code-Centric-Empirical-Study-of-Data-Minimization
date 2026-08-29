package com.example.receiptscanner.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "expenses")
public class Expense {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "description")
    public String description;

    @ColumnInfo(name = "amount")
    public double amount;

    @ColumnInfo(name = "date")
    public long date;

    @ColumnInfo(name = "image_path")
    public String imagePath;

    public Expense(String description, double amount, long date, String imagePath) {
        this.description = description;
        this.amount = amount;
        this.date = date;
        this.imagePath = imagePath;
    }
}
