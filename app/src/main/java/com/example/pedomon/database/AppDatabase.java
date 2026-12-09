package com.example.pedomon.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
        entities = {PetEntity.class, WalletEntity.class, StepHistoryEntity.class},
        version = 1,
        exportSchema = false
)

/** Base de données Room de l'appli. */
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract PetDao petDao();

    public abstract WalletDao walletDao();

    public abstract StepHistoryDao stepHistoryDao();

    /** Renvoie la base (une seule instance). */
    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "pedomon.db"
                    ).build();
                }
            }
        }
        return instance;
    }
}
