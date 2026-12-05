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
 * Petits bruitages des animaux avec SoundPool (clips courts, chargés une fois).
 * Le pool est libéré quand l'écran n'est plus visible.
 */
public final class SoundEffects {

    private static final long MIN_GAP_MS = 450;

    private static SoundPool pool;
    private static final Map<String, Integer> ids = new HashMap<>();
    private static final Set<Integer> loaded = new HashSet<>();
    private static long lastPlay = 0;

    private SoundEffects() {
    }

    public static synchronized void load(Context context) {
        if (pool != null) {
            return;
        }
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build();
        pool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (status == 0) {
                synchronized (SoundEffects.class) {
                    loaded.add(sampleId);
                }
            }
        });
        Context app = context.getApplicationContext();
        ids.put("bear", pool.load(app, R.raw.snd_bear, 1));
        ids.put("cat", pool.load(app, R.raw.snd_cat, 1));
        ids.put("rabbit", pool.load(app, R.raw.snd_rabbit, 1));
        ids.put("dog", pool.load(app, R.raw.snd_dog, 1));
        ids.put("fox", pool.load(app, R.raw.snd_fox, 1));
    }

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
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        float volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                / (float) audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        pool.play(id, volume, volume, 1, 0, 1f);
        lastPlay = now;
    }

    public static synchronized void release() {
        if (pool != null) {
            pool.release();
            pool = null;
        }
        ids.clear();
        loaded.clear();
    }
}