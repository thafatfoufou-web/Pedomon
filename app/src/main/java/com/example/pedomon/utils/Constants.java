package com.example.pedomon.utils;

import android.content.Context;

import com.example.pedomon.R;
import com.example.pedomon.models.ShopItem;

import java.util.Arrays;
import java.util.List;

/** Les constantes du jeu et du suivi des pas. */
public final class Constants {

    private Constants() {
    }

    // Économie
    public static final int STEPS_PER_COIN = 10;
    public static final int DAILY_COIN_CAP = 300;

    // Vie du compagnon
    public static final float HUNGER_DECAY_PER_HOUR = 4f;
    public static final float HAPPINESS_DECAY_PER_HOUR = 2f;
    public static final float MAX_STAT_VALUE = 100f;

    // Suivi
    public static final String PREFS_NAME = "pedomon_prefs";
    public static final String KEY_STEP_THRESHOLD = "step_threshold";
    public static final float DEFAULT_STEP_THRESHOLD = 1.2f;
    public static final String KEY_MIN_STEP_INTERVAL = "min_step_interval";
    // Environ 3 pas/s au plus rapide, et 1 pas/s au plus lent.
    public static final int MIN_CADENCE_INTERVAL_MS = 330;
    public static final int MAX_CADENCE_INTERVAL_MS = 1000;
    public static final int DEFAULT_MIN_STEP_INTERVAL = 340;
    public static final String KEY_TRACKING_ENABLED = "tracking_enabled";
    public static final String KEY_LANGUAGE = "language";
    public static final String LANGUAGE_FRENCH = "fr";
    public static final String LANGUAGE_ENGLISH = "en";

    public static final String ACTION_STEP_UPDATE = "com.example.pedomon.ACTION_STEP_UPDATE";
    public static final String ACTION_TRACKING_ERROR = "com.example.pedomon.ACTION_TRACKING_ERROR";
    public static final String ACTION_SENSOR_MISSING = "com.example.pedomon.ACTION_SENSOR_MISSING";
    public static final String ACTION_TRACKING_STATE = "com.example.pedomon.ACTION_TRACKING_STATE";
    public static final String EXTRA_TRACKING_RUNNING = "tracking_running";
    public static final String EXTRA_STEPS = "steps";
    public static final String EXTRA_COINS = "coins";
    public static final String EXTRA_DAILY_EARNED = "daily_earned";
    public static final String EXTRA_ERROR = "error";

    /** Les articles généraux de la boutique (nourriture et jouets). */
    public static List<ShopItem> shopItems(Context c) {
        return Arrays.asList(
                new ShopItem(c.getString(R.string.item_biscuit_name),
                        c.getString(R.string.item_biscuit_desc),
                        R.drawable.ic_item_biscuit, 10, 8, 0).withId("biscuit"),
                new ShopItem(c.getString(R.string.item_kibble_name),
                        c.getString(R.string.item_kibble_desc),
                        R.drawable.ic_item_kibble, 25, 20, 0).withId("kibble"),
                new ShopItem(c.getString(R.string.item_steak_name),
                        c.getString(R.string.item_steak_desc),
                        R.drawable.ic_item_steak, 60, 50, 0).withId("steak"),
                new ShopItem(c.getString(R.string.item_ball_name),
                        c.getString(R.string.item_ball_desc),
                        R.drawable.ic_item_ball, 30, 0, 20).withId("ball"),
                new ShopItem(c.getString(R.string.item_plush_name),
                        c.getString(R.string.item_plush_desc),
                        R.drawable.ic_item_plush, 50, 0, 35).withId("plush")
        );
    }
}