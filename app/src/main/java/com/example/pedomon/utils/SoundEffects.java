package com.example.pedomon.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;

import com.example.pedomon.R;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Bruitages des animaux et ronflement avec SoundPool. Les sons sont chargés une seule fois et
 * le pool est libéré quand l'écran n'est plus visible.
 */
public final class SoundEffects {

    private static final long MIN_GAP_MS = 450;
    private static final String SNORE = "snore";
    private static final float SNORE_VOLUME = 0.6f;

    private static SoundPool pool;
    private static final Map<String, Integer> ids = new HashMap<>();
    private static final Set<Integer> loaded = new HashSet<>();
    private static long lastPlay = 0;
    private static int snoreStream = 0;
    private static boolean snoreWanted = false;

    private SoundEffects() {
    }

    /** Charge tous les sons dans le SoundPool (une seule fois). */
    public static synchronized void load(Context context) {
        if (pool != null) {
            return;
        }
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        Context app = context.getApplicationContext();
        pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attrs).build();
        pool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (status == 0) {
                synchronized (SoundEffects.class) {
                    loaded.add(sampleId);
                    if (snoreWanted && ids.get(SNORE) != null && sampleId == ids.get(SNORE)) {
                        playSnoreIfLoaded(app);
                    }
                }
            }
        });
        ids.put("bear", pool.load(app, R.raw.snd_bear, 1));
        ids.put("cat", pool.load(app, R.raw.snd_cat, 1));
        ids.put("rabbit", pool.load(app, R.raw.snd_rabbit, 1));
        ids.put("dog", pool.load(app, R.raw.snd_dog, 1));
        ids.put("fox", pool.load(app, R.raw.snd_fox, 1));
        ids.put(SNORE, pool.load(app, R.raw.snd_snore, 1));
    }

    /**
     * Joue le son d'un animal, sauf si les sons sont coupés ou si le dernier son est trop
     * récent.
     */
    public static synchronized void play(Context context, String speciesId) {
        if (pool == null || !AudioSettings.isSoundOn(context)) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastPlay < MIN_GAP_MS) {
            return;
        }
        Integer id = ids.get(speciesId);
        if (id == null || !loaded.contains(id)) {
            return;
        }
        float volume = currentVolume(context);
        pool.play(id, volume, volume, 1, 0, 1f);
        lastPlay = now;
    }

    /** Lance le ronflement en boucle, si les sons sont activés. */
    public static synchronized void startSnore(Context context) {
        if (pool == null || snoreStream != 0 || !AudioSettings.isSoundOn(context)) {
            return;
        }
        snoreWanted = true;
        playSnoreIfLoaded(context.getApplicationContext());
    }

    /** Arrête le ronflement. */
    public static synchronized void stopSnore() {
        snoreWanted = false;
        if (pool != null && snoreStream != 0) {
            pool.stop(snoreStream);
        }
        snoreStream = 0;
    }

    /** Joue le ronflement s'il est chargé et qu'il ne joue pas déjà. */
    private static void playSnoreIfLoaded(Context context) {
        Integer id = ids.get(SNORE);
        if (pool == null || id == null || !loaded.contains(id) || snoreStream != 0) {
            return;
        }
        float volume = currentVolume(context) * SNORE_VOLUME;
        snoreStream = pool.play(id, volume, volume, 0, -1, 1f);
    }

    /** Volume média du téléphone, entre 0 et 1. */
    private static float currentVolume(Context context) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                / (float) audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    }

    /** Libère le SoundPool, ce qui arrête tous les sons. */
    public static synchronized void release() {
        if (pool != null) {
            pool.release();
            pool = null;
        }
        ids.clear();
        loaded.clear();
        snoreStream = 0;
        snoreWanted = false;
    }
}