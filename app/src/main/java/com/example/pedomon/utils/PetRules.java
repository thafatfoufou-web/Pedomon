package com.example.pedomon.utils;

/**
 * Règles simples pour l'état et la décroissance du compagnon.
 */
public final class PetRules {

    public static final String STATE_HAPPY = "happy";
    public static final String STATE_HUNGRY = "hungry";
    public static final String STATE_SAD = "sad";

    private static final float LOW_THRESHOLD = 40f;

    private PetRules() {
    }

    /**
     * Faim basse = affamé, bonheur bas = triste.
     * Si les deux sont bas, la statistique la plus basse décide.
     */
    public static String getState(float hunger, float happiness) {
        boolean hungry = hunger < LOW_THRESHOLD;
        boolean sad = happiness < LOW_THRESHOLD;
        if (hungry && sad) {
            return hunger <= happiness ? STATE_HUNGRY : STATE_SAD;
        }
        if (hungry) {
            return STATE_HUNGRY;
        }
        if (sad) {
            return STATE_SAD;
        }
        return STATE_HAPPY;
    }

    /**
     * Retire une valeur selon le temps écoulé depuis la dernière mise à jour.
     */
    public static float decay(float value, float decayPerHour, long elapsedMillis) {
        if (elapsedMillis <= 0) {
            return value;
        }
        float hours = elapsedMillis / 3600000f;
        return Math.max(0f, value - decayPerHour * hours);
    }

    public static float addAndClamp(float value, int gain) {
        return Math.max(0f, Math.min(Constants.MAX_STAT_VALUE, value + gain));
    }
}