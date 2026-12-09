package com.example.pedomon.sensors;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.example.pedomon.utils.Constants;

/**
 * Détection des pas avec l'accéléromètre. On enlève la gravité avec un filtre passe-bas puis
 * on cherche les pics. Le premier pic sert de repère, et un pas est compté seulement si le pic
 * suivant arrive à un rythme de marche (1 à 3 pas par seconde). Les seuils se règlent dans les
 * paramètres.
 */
public class StepDetector implements SensorEventListener {

    /** Prévenu à chaque pas détecté. */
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

    /** threshold est la sensibilité et minIntervalMs le temps minimum entre deux pas. */
    public StepDetector(float threshold, long minIntervalMs, StepListener listener) {
        this.threshold = threshold;
        this.minIntervalMs = minIntervalMs;
        this.listener = listener;
        this.startTime = System.currentTimeMillis();
    }

    /**
     * Appelée à chaque mesure : calcule l'accélération sans la gravité et repère les pics. Un
     * choc trop violent est ignoré.
     */
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        float magnitude = (float) Math.sqrt(x * x + y * y + z * z);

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

    /**
     * Décide si un pic est un vrai pas : on ignore les 500 premières ms et il faut respecter
     * la cadence de marche.
     */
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

    /** Pas utilisée. */
    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
