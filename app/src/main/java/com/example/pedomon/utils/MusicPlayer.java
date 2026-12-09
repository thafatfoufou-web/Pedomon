package com.example.pedomon.utils;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;

import com.example.pedomon.R;

/**
 * Musique de fond avec MediaPlayer, en boucle. Elle ne démarre pas si la batterie est basse ou
 * si une autre appli joue déjà de la musique, et elle est libérée quand l'écran n'est plus
 * visible.
 */
public final class MusicPlayer {

    private static final float VOLUME = 0.35f;

    private static MediaPlayer player;

    private MusicPlayer() {
    }

    /**
     * Lance la musique, sauf si elle est désactivée, si la batterie est basse ou si une autre
     * appli joue déjà.
     */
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

    /** Arrête la musique et libère le lecteur. */
    public static synchronized void stop() {
        if (player != null) {
            player.release();
            player = null;
        }
    }
}