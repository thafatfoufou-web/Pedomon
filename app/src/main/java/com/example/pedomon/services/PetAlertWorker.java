package com.example.pedomon.services;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.pedomon.R;
import com.example.pedomon.activities.MainActivity;
import com.example.pedomon.database.AppDatabase;
import com.example.pedomon.database.PetEntity;
import com.example.pedomon.models.Species;
import com.example.pedomon.utils.Constants;
import com.example.pedomon.utils.PetRules;

/**
 * Vérifie de temps en temps l'état du compagnon et envoie une notification s'il a faim ou s'il
 * est triste.
 */
public class PetAlertWorker extends Worker {

    public static final int NOTIFICATION_ID = 2001;
    private static final String CHANNEL_ID = "pedomon_pet";
    private static final String KEY_LAST_TIME = "pet_alert_time";
    private static final String KEY_LAST_STATE = "pet_alert_state";
    private static final long COOLDOWN_MS = 6L * 60 * 60 * 1000;

    /** Constructeur demandé par WorkManager. */
    public PetAlertWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /**
     * Calcule l'état actuel du compagnon et envoie une alerte s'il a faim ou s'il est triste.
     * Pas plus d'une fois toutes les 6 heures pour le même état.
     */
    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        PetEntity pet = AppDatabase.getInstance(context).petDao().getPet();
        if (pet == null) {
            return Result.success();
        }

        Species species = Species.current(context);
        long now = System.currentTimeMillis();
        long elapsed = now - pet.getLastUpdate();
        float hunger = PetRules.decay(pet.getHunger(),
                Constants.HUNGER_DECAY_PER_HOUR * species.hungerMult, elapsed);
        float happiness = PetRules.decay(pet.getHappiness(),
                Constants.HAPPINESS_DECAY_PER_HOUR * species.happinessMult, elapsed);
        String state = PetRules.getState(hunger, happiness);

        SharedPreferences prefs = context.getSharedPreferences(
                Constants.PREFS_NAME, Context.MODE_PRIVATE);

        if (PetRules.STATE_HAPPY.equals(state)) {
            prefs.edit().remove(KEY_LAST_STATE).apply();
            return Result.success();
        }

        String lastState = prefs.getString(KEY_LAST_STATE, "");
        long lastTime = prefs.getLong(KEY_LAST_TIME, 0);
        if (state.equals(lastState) && now - lastTime < COOLDOWN_MS) {
            return Result.success();
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        send(context, pet.getName(), PetRules.STATE_HUNGRY.equals(state));
        prefs.edit().putString(KEY_LAST_STATE, state).putLong(KEY_LAST_TIME, now).apply();
        return Result.success();
    }

    /** Crée le canal si besoin et affiche la notification. */
    private void send(Context context, String name, boolean hungry) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.notif_channel_desc));
        manager.createNotificationChannel(channel);

        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, 2, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_paw)
                .setContentTitle(context.getString(
                        hungry ? R.string.notif_hungry_title : R.string.notif_sad_title, name))
                .setContentText(context.getString(
                        hungry ? R.string.notif_hungry_text : R.string.notif_sad_text))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build();
        manager.notify(NOTIFICATION_ID, notification);
    }
}