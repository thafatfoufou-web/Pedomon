package com.example.pedomon.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface PetDao {

    /** Le compagnon (il n'y en a qu'un, avec l'id 1). */
    @Query("SELECT * FROM pets WHERE id = 1")
    PetEntity getPet();

    /** Ajoute le compagnon ou le remplace. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(PetEntity pet);

    /** Met à jour le compagnon. */
    @Update
    void update(PetEntity pet);

    /** Supprime le compagnon. */
    @Query("DELETE FROM pets WHERE id = 1")
    void deletePet();
}
