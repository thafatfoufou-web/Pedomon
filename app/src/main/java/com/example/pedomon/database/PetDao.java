package com.example.pedomon.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface PetDao {

    @Query("SELECT * FROM pets WHERE id = 1")
    PetEntity getPet();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(PetEntity pet);

    @Update
    void update(PetEntity pet);

    @Query("DELETE FROM pets WHERE id = 1")
    void deletePet();
}
