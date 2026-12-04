package com.example.pedomon.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface WalletDao {

    @Query("SELECT * FROM wallet WHERE id = 1")
    WalletEntity getWallet();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(WalletEntity wallet);

    @Update
    void update(WalletEntity wallet);
}
