package com.example.pedomon.utils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Fonctions pour les dates de l'historique. */
public final class DateUtils {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    private DateUtils() {
    }

    /** Date d'aujourd'hui sous la forme 2026-12-09. */
    public static String todayKey() {
        return LocalDate.now().toString();
    }

    /** Met la date en forme pour l'affichage, en français et avec une majuscule au début. */
    public static String formatForDisplay(String dateKey) {
        try {
            String text = LocalDate.parse(dateKey).format(DISPLAY_FORMAT);
            if (text.isEmpty()) {
                return dateKey;
            }
            return Character.toUpperCase(text.charAt(0)) + text.substring(1);
        } catch (Exception e) {
            return dateKey;
        }
    }
}
