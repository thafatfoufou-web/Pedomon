package com.example.pedomon.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** Gère les caresses : 10 charges au maximum, une charge revient toutes les 15 secondes. */
public class Petting {

    public static final float MAX_CHARGES = 10f;
    public static final long MS_PER_CHARGE = 15000;
    public static final float HAPPINESS_PER_PET = 1.5f;

    private static final String KEY_CHARGES = "pet_charges";
    private static final String KEY_TIME = "pet_charges_time";

    /** Utilise une charge si possible. Renvoie false si le compagnon est fatigué. */
    public static boolean consume(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                Constants.PREFS_NAME, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        float charges = prefs.getFloat(KEY_CHARGES, MAX_CHARGES);
        long last = prefs.getLong(KEY_TIME, now);

        charges = Math.min(MAX_CHARGES, charges + (now - last) / (float) MS_PER_CHARGE);
        boolean ok = charges >= 1f;
        if (ok) {
            charges -= 1f;
        }
        prefs.edit().putFloat(KEY_CHARGES, charges).putLong(KEY_TIME, now).apply();
        return ok;
    }
}
