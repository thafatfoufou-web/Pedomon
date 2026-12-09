package com.example.pedomon.utils;

/** Règles pour l'état du compagnon et la baisse des jauges. */
public final class PetRules {

    public static final String STATE_HAPPY = "happy";
    public static final String STATE_HUNGRY = "hungry";
    public static final String STATE_SAD = "sad";

    private static final float LOW_THRESHOLD = 40f;

    private PetRules() {
    }

    /**
     * Donne l'état du compagnon. Si la faim et le bonheur sont bas tous les deux, la jauge la
     * plus basse décide.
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

    /** Fait baisser une jauge selon le temps passé depuis la dernière mise à jour. */
    public static float decay(float value, float decayPerHour, long elapsedMillis) {
        if (elapsedMillis <= 0) {
            return value;
        }
        float hours = elapsedMillis / 3600000f;
        return Math.max(0f, value - decayPerHour * hours);
    }

    /** Ajoute un gain en gardant la jauge entre 0 et 100. */
    public static float addAndClamp(float value, int gain) {
        return Math.max(0f, Math.min(Constants.MAX_STAT_VALUE, value + gain));
    }
}