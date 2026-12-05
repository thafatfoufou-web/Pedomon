package com.example.pedomon.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.pedomon.models.ShopItem;
import com.example.pedomon.models.Species;

import java.util.ArrayList;
import java.util.List;

/**
 * Sac du joueur : nombre d'exemplaires par article, stocké dans les préférences.
 */
public final class Inventory {

    private static final String PREFIX = "inv_";

    private Inventory() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int count(Context context, String id) {
        return prefs(context).getInt(PREFIX + id, 0);
    }

    public static void add(Context context, String id) {
        if (id == null) {
            return;
        }
        prefs(context).edit().putInt(PREFIX + id, count(context, id) + 1).apply();
    }

    public static boolean remove(Context context, String id) {
        int n = id == null ? 0 : count(context, id);
        if (n <= 0) {
            return false;
        }
        prefs(context).edit().putInt(PREFIX + id, n - 1).apply();
        return true;
    }

    /** Tous les articles du jeu, spéciaux de chaque animal puis articles communs. */
    public static List<ShopItem> catalog(Context context) {
        List<ShopItem> all = new ArrayList<>();
        for (Species s : Species.ALL) {
            all.addAll(s.specialItems(context));
        }
        all.addAll(Constants.shopItems(context));
        return all;
    }

    public static List<ShopItem> owned(Context context) {
        List<ShopItem> result = new ArrayList<>();
        for (ShopItem item : catalog(context)) {
            if (item.getId() != null && count(context, item.getId()) > 0) {
                result.add(item);
            }
        }
        return result;
    }
}