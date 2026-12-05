package com.example.pedomon.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.example.pedomon.R;
import com.example.pedomon.activities.MainActivity;
import com.example.pedomon.repository.PedomonRepository;
import com.example.pedomon.sensors.StepDetector;
import com.example.pedomon.utils.BatteryHelper;
import com.example.pedomon.utils.Constants;

/**
 * Service de premier plan qui garde l'accéléromètre actif quand l'application
 * est en arrière-plan ou quand l'écran est éteint.
 * Il adapte sa consommation selon le niveau de batterie.
 */
public class StepTrackingService extends Service implements StepDetector.StepListener {

    private static final String TAG = "StepTrackingService";
    private static final String CHANNEL_ID = "pedomon_steps";
    private static final int NOTIFICATION_ID = 1001;
    private static final int PAUSED_NOTIFICATION_ID = 1002;

    /** Période d'échantillonnage en mode économie (microsecondes). */
    private static final int ECO_SAMPLING_US = 100_000;
    private static final long NOTIFICATION_PERIOD_MS = 5000;
    private static final long ECO_NOTIFICATION_PERIOD_MS = 30000;

    public static final String ACTION_START = "com.example.pedomon.START_TRACKING";
    public static final String ACTION_STOP = "com.example.pedomon.STOP_TRACKING";

    public static volatile boolean isRunning = false;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private StepDetector stepDetector;
    private PedomonRepository repository;
    private SharedPreferences preferences;

    private boolean sensorRegistered = false;
    private boolean batteryReceiverRegistered = false;
    private int batteryMode = BatteryHelper.NORMAL;
    private int todaySteps = 0;
    private int coins = 0;
    private long lastNotificationUpdate = 0;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            applyBatteryMode(BatteryHelper.modeFrom(intent));
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        repository = PedomonRepository.getInstance(this);
        preferences = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();

        if (ACTION_STOP.equals(action)) {
            stopTracking();
            return START_NOT_STICKY;
        }

        startTracking();
        return START_STICKY;
    }

    private void startTracking() {
        batteryMode = BatteryHelper.mode(this);

        try {
            Notification notification = buildNotification(0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (Exception e) {
            Log.e(TAG, "Impossible de démarrer le service de premier plan", e);
            sendError(e.getMessage() == null ? "service indisponible" : e.getMessage());
            stopSelf();
            return;
        }

        if (accelerometer == null) {
            preferences.edit().putBoolean(Constants.KEY_TRACKING_ENABLED, false).apply();
            sendSensorMissing();
            stopTracking();
            return;
        }

        // Batterie presque vide : on ne démarre pas le capteur du tout.
        if (batteryMode == BatteryHelper.CRITICAL) {
            notifyPaused();
            stopTracking();
            return;
        }

        if (!sensorRegistered && !registerSensor()) {
            sendError("capteur indisponible");
            stopTracking();
            return;
        }

        isRunning = true;
        preferences.edit().putBoolean(Constants.KEY_TRACKING_ENABLED, true).apply();
        broadcastTrackingState(true);
        registerBatteryReceiver();

        repository.getTodaySummary(summary -> {
            if (summary != null) {
                todaySteps = summary.steps;
                coins = summary.balance;
                updateNotification();
            }
        });
    }

    /** Enregistre le capteur avec une fréquence adaptée à la batterie. */
    private boolean registerSensor() {
        float threshold = preferences.getFloat(Constants.KEY_STEP_THRESHOLD,
                Constants.DEFAULT_STEP_THRESHOLD);
        long minInterval = preferences.getInt(Constants.KEY_MIN_STEP_INTERVAL,
                Constants.DEFAULT_MIN_STEP_INTERVAL);
        stepDetector = new StepDetector(threshold, minInterval, this);
        int rate = batteryMode == BatteryHelper.NORMAL
                ? SensorManager.SENSOR_DELAY_UI : ECO_SAMPLING_US;
        sensorRegistered = sensorManager.registerListener(stepDetector, accelerometer, rate);
        return sensorRegistered;
    }

    private void registerBatteryReceiver() {
        if (batteryReceiverRegistered) {
            return;
        }
        ContextCompat.registerReceiver(this, batteryReceiver,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        batteryReceiverRegistered = true;
    }

    private void unregisterBatteryReceiver() {
        if (batteryReceiverRegistered) {
            unregisterReceiver(batteryReceiver);
            batteryReceiverRegistered = false;
        }
    }

    /** Réagit à un changement de niveau (normal, bas, critique). */
    private void applyBatteryMode(int newMode) {
        if (!isRunning || newMode == batteryMode) {
            return;
        }
        batteryMode = newMode;

        if (newMode == BatteryHelper.CRITICAL) {
            notifyPaused();
            stopTracking();
            return;
        }

        unregisterSensor();
        if (!registerSensor()) {
            sendError("capteur indisponible");
            stopTracking();
            return;
        }
        updateNotification();
    }

    private void stopTracking() {
        unregisterBatteryReceiver();
        unregisterSensor();
        repository.flush();
        isRunning = false;
        preferences.edit().putBoolean(Constants.KEY_TRACKING_ENABLED, false).apply();
        broadcastTrackingState(false);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void unregisterSensor() {
        if (sensorRegistered && sensorManager != null && stepDetector != null) {
            sensorManager.unregisterListener(stepDetector);
            sensorRegistered = false;
        }
    }

    @Override
    public void onStep() {
        repository.addStep(update -> {
            if (update == null) {
                return;
            }
            todaySteps = update.steps;
            coins = update.balance;

            Intent broadcast = new Intent(Constants.ACTION_STEP_UPDATE);
            broadcast.setPackage(getPackageName());
            broadcast.putExtra(Constants.EXTRA_STEPS, update.steps);
            broadcast.putExtra(Constants.EXTRA_COINS, update.balance);
            broadcast.putExtra(Constants.EXTRA_DAILY_EARNED, update.coinsEarned);
            sendBroadcast(broadcast);

            long period = batteryMode == BatteryHelper.NORMAL
                    ? NOTIFICATION_PERIOD_MS : ECO_NOTIFICATION_PERIOD_MS;
            long now = System.currentTimeMillis();
            if (now - lastNotificationUpdate > period) {
                lastNotificationUpdate = now;
                updateNotification();
            }
        });
    }

    private void updateNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, buildNotification(coins));
        }
    }

    private Notification buildNotification(int currentCoins) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPending = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, StepTrackingService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 1, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String text = getString(R.string.notification_text, todaySteps, currentCoins);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_paw)
                .setContentIntent(openPending)
                .addAction(0, getString(R.string.notification_stop), stopPending)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE);
        if (batteryMode != BatteryHelper.NORMAL) {
            builder.setSubText(getString(R.string.eco_mode_label));
        }
        return builder.build();
    }

    /** Prévient le joueur que le suivi s'est arrêté pour économiser la batterie. */
    private void notifyPaused() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(this, 3, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.battery_paused_title))
                .setContentText(getString(R.string.battery_paused_text))
                .setSmallIcon(R.drawable.ic_paw)
                .setContentIntent(openPending)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
        manager.notify(PAUSED_NOTIFICATION_ID, notification);
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription(getString(R.string.notification_channel_desc));
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    private void sendSensorMissing() {
        Intent intent = new Intent(Constants.ACTION_SENSOR_MISSING);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    private void sendError(String message) {
        Intent intent = new Intent(Constants.ACTION_TRACKING_ERROR);
        intent.setPackage(getPackageName());
        intent.putExtra(Constants.EXTRA_ERROR, message);
        sendBroadcast(intent);
    }

    private void broadcastTrackingState(boolean running) {
        Intent intent = new Intent(Constants.ACTION_TRACKING_STATE);
        intent.setPackage(getPackageName());
        intent.putExtra(Constants.EXTRA_TRACKING_RUNNING, running);
        sendBroadcast(intent);
    }

    @Override
    public void onDestroy() {
        boolean wasRunning = isRunning;
        unregisterBatteryReceiver();
        unregisterSensor();
        repository.flush();
        isRunning = false;
        if (preferences != null) {
            preferences.edit().putBoolean(Constants.KEY_TRACKING_ENABLED, false).apply();
        }
        if (wasRunning) {
            broadcastTrackingState(false);
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}