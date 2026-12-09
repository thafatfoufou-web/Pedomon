package com.example.pedomon.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Table des compagnons. */
@Entity(tableName = "pets")
public class PetEntity {

    @PrimaryKey
    private int id;

    private String name;
    private float hunger;
    private float happiness;
    private long lastUpdate;

    public PetEntity(int id, String name, float hunger, float happiness, long lastUpdate) {
        this.id = id;
        this.name = name;
        this.hunger = hunger;
        this.happiness = happiness;
        this.lastUpdate = lastUpdate;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public float getHunger() {
        return hunger;
    }

    public void setHunger(float hunger) {
        this.hunger = hunger;
    }

    public float getHappiness() {
        return happiness;
    }

    public void setHappiness(float happiness) {
        this.happiness = happiness;
    }

    public long getLastUpdate() {
        return lastUpdate;
    }

    public void setLastUpdate(long lastUpdate) {
        this.lastUpdate = lastUpdate;
    }
}
