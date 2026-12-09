package com.example.pedomon.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Table du portefeuille (solde de PawCoins). */
@Entity(tableName = "wallet")
public class WalletEntity {

    @PrimaryKey
    private int id;

    private int balance;
    private int dailyEarned;
    private String dailyDate;

    public WalletEntity(int id, int balance, int dailyEarned, String dailyDate) {
        this.id = id;
        this.balance = balance;
        this.dailyEarned = dailyEarned;
        this.dailyDate = dailyDate;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getBalance() {
        return balance;
    }

    public void setBalance(int balance) {
        this.balance = balance;
    }

    public int getDailyEarned() {
        return dailyEarned;
    }

    public void setDailyEarned(int dailyEarned) {
        this.dailyEarned = dailyEarned;
    }

    public String getDailyDate() {
        return dailyDate;
    }

    public void setDailyDate(String dailyDate) {
        this.dailyDate = dailyDate;
    }
}
