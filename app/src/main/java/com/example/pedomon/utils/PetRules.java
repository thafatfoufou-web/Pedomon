package com.example.pedomon.utils;

/**
 * Règles simples pour l'état et la décroissance du compagnon.
 */
public final class PetRules {

    public static final String STATE_HAPPY = "happy";
    public static final String STATE_HUNGRY = "hungry";
    public static final String STATE_SAD = "sad";

    private PetRules() {
    }

    /**
     * L'état dépend uniquement des statistiques du compagnon.
     */
    public static String getState(float hunger, float happiness) {
        if (hunger < 30f || happiness < 30f) {
            return STATE_SAD;
        }
        if (hunger < 60f || happiness < 60f) {
            return STATE_HUNGRY;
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
