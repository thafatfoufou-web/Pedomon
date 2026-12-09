package com.example.pedomon.database;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Table de l'historique : une ligne par jour. */
@Entity(tableName = "step_history", indices = {@Index(value = "date", unique = true)})
public class StepHistoryEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String date;
    private int steps;
    private int coinsEarned;

    public StepHistoryEntity(String date, int steps, int coinsEarned) {
        this.date = date;
        this.steps = steps;
        this.coinsEarned = coinsEarned;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public int getCoinsEarned() {
        return coinsEarned;
    }

    public void setCoinsEarned(int coinsEarned) {
        this.coinsEarned = coinsEarned;
    }
}
