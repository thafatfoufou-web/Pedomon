package com.example.pedomon.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** Réglages du son : bruitages et musique. */
public final class AudioSettings {

    private static final String KEY_SOUND = "audio_sound";
    private static final String KEY_MUSIC = "audio_music";

    private AudioSettings() {
    }

    /** Raccourci pour ouvrir les préférences. */
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Vrai si les bruitages sont activés. */
    public static boolean isSoundOn(Context c) {
        return prefs(c).getBoolean(KEY_SOUND, true);
    }

    /** Active ou coupe les bruitages. */
    public static void setSoundOn(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_SOUND, on).apply();
    }

    /** Vrai si la musique est activée. */
    public static boolean isMusicOn(Context c) {
        return prefs(c).getBoolean(KEY_MUSIC, true);
    }

    /** Active ou coupe la musique. */
    public static void setMusicOn(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_MUSIC, on).apply();
    }
}