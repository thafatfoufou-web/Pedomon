package com.example.pedomon.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface WalletDao {

    /** Le portefeuille (un seul, avec l'id 1). */
    @Query("SELECT * FROM wallet WHERE id = 1")
    WalletEntity getWallet();

    /** Ajoute le portefeuille ou le remplace. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(WalletEntity wallet);

    /** Met à jour le portefeuille. */
    @Update
    void update(WalletEntity wallet);
}
