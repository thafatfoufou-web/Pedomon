package com.example.pedomon.sensors;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.example.pedomon.utils.Constants;

/**
 * Détection de pas à partir de l'accéléromètre.
 *
 * Le principe : on retire la gravité avec un filtre passe-bas, puis on détecte
 * les pics d'accélération. Le premier pic sert seulement de repère : un pas
 * n'est compté que si le pic suivant arrive dans une cadence de marche
 * (environ 1 à 3 pas par seconde). Les seuils restent réglables.
 */
public class StepDetector implements SensorEventListener {

    public interface StepListener {
        void onStep();
    }

    private static final float GRAVITY_FILTER = 0.8f;
    private static final float RESET_RATIO = 0.4f;
    private static final float MAX_MAGNITUDE = 35f;
    private static final long WARM_UP_MS = 500;

    private final float threshold;
    private final long minIntervalMs;
    private final StepListener listener;
    private final long startTime;

    private float gravity = SensorManager.GRAVITY_EARTH;
    private boolean peakActive = false;
    private long lastStepTime = 0;

    public StepDetector(float threshold, long minIntervalMs, StepListener listener) {
        this.threshold = threshold;
        this.minIntervalMs = minIntervalMs;
        this.listener = listener;
        this.startTime = System.currentTimeMillis();
        this.gravity = SensorManager.GRAVITY_EARTH;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        float magnitude = (float) Math.sqrt(x * x + y * y + z * z);

        // Un choc brutal (téléphone qui tombe, impact) ne doit pas compter.
        if (magnitude > MAX_MAGNITUDE) {
            peakActive = true;
            return;
        }

        gravity = GRAVITY_FILTER * gravity + (1f - GRAVITY_FILTER) * magnitude;
        float linearAcceleration = magnitude - gravity;

        if (linearAcceleration > threshold && !peakActive) {
            peakActive = true;
            handlePeak();
        } else if (linearAcceleration < threshold * RESET_RATIO) {
            peakActive = false;
        }
    }

    private void handlePeak() {
        long now = System.currentTimeMillis();
        if (now - startTime < WARM_UP_MS) {
            return;
        }

        if (lastStepTime == 0) {
            lastStepTime = now;
            return;
        }

        long interval = now - lastStepTime;
        lastStepTime = now;

        long minimum = Math.max(minIntervalMs, Constants.MIN_CADENCE_INTERVAL_MS);
        if (interval < minimum || interval > Constants.MAX_CADENCE_INTERVAL_MS) {
            return;
        }

        listener.onStep();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Aucun traitement nécessaire.
    }
}
