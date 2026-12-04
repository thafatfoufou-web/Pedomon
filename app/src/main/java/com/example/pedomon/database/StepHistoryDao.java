package com.example.pedomon.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface StepHistoryDao {

    @Query("SELECT * FROM step_history WHERE date = :date LIMIT 1")
    StepHistoryEntity getByDate(String date);

    @Query("SELECT * FROM step_history ORDER BY date DESC")
    List<StepHistoryEntity> getAll();

    @Insert
    long insert(StepHistoryEntity history);

    @Update
    void update(StepHistoryEntity history);
}
