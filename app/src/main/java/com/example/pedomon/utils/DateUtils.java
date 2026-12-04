package com.example.pedomon.utils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Aide pour manipuler les dates des historiques.
 */
public final class DateUtils {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    private DateUtils() {
    }

    public static String todayKey() {
        return LocalDate.now().toString();
    }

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
