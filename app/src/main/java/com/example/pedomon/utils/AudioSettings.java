package com.example.pedomon.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** Préférences audio : effets sonores et musique de fond. */
public final class AudioSettings {

    private static final String KEY_SOUND = "audio_sound";
    private static final String KEY_MUSIC = "audio_music";

    private AudioSettings() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isSoundOn(Context c) {
        return prefs(c).getBoolean(KEY_SOUND, true);
    }

    public static void setSoundOn(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_SOUND, on).apply();
    }

    public static boolean isMusicOn(Context c) {
        return prefs(c).getBoolean(KEY_MUSIC, true);
    }

    public static void setMusicOn(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_MUSIC, on).apply();
    }
}