package com.example.pedomon.utils;

/**
 * Calculs de l'économie PawCoins.
 */
public final class EconomyRules {

    private EconomyRules() {
    }

    /**
     * Nombre total de PawCoins gagnés pour un nombre de pas dans la journée.
     * Le plafond quotidien est appliqué ici.
     */
    public static int coinsForSteps(int steps) {
        if (steps <= 0) {
            return 0;
        }
        return Math.min(Constants.DAILY_COIN_CAP, steps / Constants.STEPS_PER_COIN);
    }

    /**
     * PawCoins à ajouter au portefeuille quand on passe de previousCoins à un
     * nouveau nombre de pas. La valeur ne peut jamais être négative.
     */
    public static int coinDelta(int previousCoins, int steps) {
        return Math.max(0, coinsForSteps(steps) - previousCoins);
    }

    public static int clampStat(float value) {
        return (int) Math.max(0, Math.min(Constants.MAX_STAT_VALUE, value));
    }
}
