package com.example.pedomon.utils;

/** Calculs pour les PawCoins. */
public final class EconomyRules {

    private EconomyRules() {
    }

    /** Total de PawCoins gagnés pour un nombre de pas, avec le plafond du jour. */
    public static int coinsForSteps(int steps) {
        if (steps <= 0) {
            return 0;
        }
        return Math.min(Constants.DAILY_COIN_CAP, steps / Constants.STEPS_PER_COIN);
    }

    /**
     * PawCoins à ajouter quand on passe de previousCoins au nombre de pas actuel. Jamais
     * négatif.
     */
    public static int coinDelta(int previousCoins, int steps) {
        return Math.max(0, coinsForSteps(steps) - previousCoins);
    }
}
