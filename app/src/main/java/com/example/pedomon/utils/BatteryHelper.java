package com.example.pedomon.utils;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

/** Lit le niveau de batterie avec le broadcast ACTION_BATTERY_CHANGED. */
public final class BatteryHelper {

    public static final int NORMAL = 0;
    public static final int LOW = 1;
    public static final int CRITICAL = 2;

    public static final int LOW_PERCENT = 20;
    public static final int CRITICAL_PERCENT = 5;

    private BatteryHelper() {
    }

    /** Lit le mode de batterie actuel. */
    public static int mode(Context context) {
        Intent intent = context.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return modeFrom(intent);
    }

    /**
     * Calcule le mode (normal, bas ou critique) à partir du broadcast. Si le téléphone est
     * branché, c'est toujours normal.
     */
    public static int modeFrom(Intent intent) {
        if (intent == null) {
            return NORMAL;
        }
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        if (level < 0 || scale <= 0 || plugged != 0) {
            return NORMAL;
        }
        int percent = level * 100 / scale;
        if (percent <= CRITICAL_PERCENT) {
            return CRITICAL;
        }
        if (percent <= LOW_PERCENT) {
            return LOW;
        }
        return NORMAL;
    }
}