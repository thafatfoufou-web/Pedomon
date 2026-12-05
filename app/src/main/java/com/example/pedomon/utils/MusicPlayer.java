package com.example.pedomon.utils;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;

import com.example.pedomon.R;

/**
 * Musique de fond (MediaPlayer, longue durée, en boucle).
 * Économie d'énergie : jamais lancée si la batterie est basse, ni si une autre
 * application joue déjà de la musique, et libérée dès que l'écran disparaît.
 */
public final class MusicPlayer {

    private static final float VOLUME = 0.35f;

    private static MediaPlayer player;

    private MusicPlayer() {
    }

    public static synchronized void start(Context context) {
        if (player != null || !AudioSettings.isMusicOn(context)) {
            return;
        }
        if (BatteryHelper.mode(context) != BatteryHelper.NORMAL) {
            return;
        }
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audio != null && audio.isMusicActive()) {
            return;
        }
        player = MediaPlayer.create(context.getApplicationContext(), R.raw.music_loop);
        if (player == null) {
            return;
        }
        player.setLooping(true);
        player.setVolume(VOLUME, VOLUME);
        player.start();
    }

    public static synchronized void stop() {
        if (player != null) {
            player.release();
            player = null;
        }
    }
}