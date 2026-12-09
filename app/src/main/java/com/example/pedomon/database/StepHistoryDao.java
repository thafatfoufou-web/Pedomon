package com.example.pedomon.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface StepHistoryDao {

    /** L'historique d'un jour. */
    @Query("SELECT * FROM step_history WHERE date = :date LIMIT 1")
    StepHistoryEntity getByDate(String date);

    /** Tous les jours, du plus récent au plus ancien. */
    @Query("SELECT * FROM step_history ORDER BY date DESC")
    List<StepHistoryEntity> getAll();

    /** Ajoute un jour et renvoie son id. */
    @Insert
    long insert(StepHistoryEntity history);

    /** Met à jour un jour. */
    @Update
    void update(StepHistoryEntity history);
}
