package com.example.pedomon.models;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.pedomon.R;
import com.example.pedomon.utils.Constants;

import java.util.ArrayList;
import java.util.List;

/** Les espèces de compagnon, avec leurs images et leur vitesse de baisse des jauges. */
public class Species {

    private static final String KEY_SPECIES = "pet_species_id";

    public final String id;
    public final int nameRes;
    public final int traitRes;
    public final int happy;
    public final int hungry;
    public final int sad;
    public final float hungerMult;
    public final float happinessMult;

    private Species(String id, int nameRes, int traitRes, int happy, int hungry, int sad,
                    float hungerMult, float happinessMult) {
        this.id = id;
        this.nameRes = nameRes;
        this.traitRes = traitRes;
        this.happy = happy;
        this.hungry = hungry;
        this.sad = sad;
        this.hungerMult = hungerMult;
        this.happinessMult = happinessMult;
    }

    public static final Species[] ALL = {
            new Species("bear", R.string.species_bear, R.string.trait_bear,
                    R.drawable.pet_happy, R.drawable.pet_hungry, R.drawable.pet_sad,
                    1.5f, 1.0f),
            new Species("cat", R.string.species_cat, R.string.trait_cat,
                    R.drawable.pet_cat_happy, R.drawable.pet_cat_hungry, R.drawable.pet_cat_sad,
                    1.2f, 0.6f),
            new Species("rabbit", R.string.species_rabbit, R.string.trait_rabbit,
                    R.drawable.pet_rabbit_happy, R.drawable.pet_rabbit_hungry,
                    R.drawable.pet_rabbit_sad, 0.9f, 1.6f),
            new Species("dog", R.string.species_dog, R.string.trait_dog,
                    R.drawable.pet_dog_happy, R.drawable.pet_dog_hungry,
                    R.drawable.pet_dog_sad, 1.3f, 0.8f),
            new Species("fox", R.string.species_fox, R.string.trait_fox,
                    R.drawable.pet_fox_happy, R.drawable.pet_fox_hungry,
                    R.drawable.pet_fox_sad, 0.7f, 1.3f)
    };

    /** L'article spécial de cette espèce (son favori, effet doublé). */
    public List<ShopItem> specialItems(Context context) {
        List<ShopItem> list = new ArrayList<>();
        switch (id) {
            case "bear":
                list.add(new ShopItem(context.getString(R.string.item_honey_name),
                        context.getString(R.string.item_honey_desc),
                        R.drawable.ic_item_honey, 30, 25, 5).withId("honey"));
                break;
            case "cat":
                list.add(new ShopItem(context.getString(R.string.item_yarn_name),
                        context.getString(R.string.item_yarn_desc),
                        R.drawable.ic_item_yarn, 25, 0, 20).withId("yarn"));
                break;
            case "rabbit":
                list.add(new ShopItem(context.getString(R.string.item_carrot_name),
                        context.getString(R.string.item_carrot_desc),
                        R.drawable.ic_item_carrot, 25, 15, 12).withId("carrot"));
                break;
            case "dog":
                list.add(new ShopItem(context.getString(R.string.item_bone_name),
                        context.getString(R.string.item_bone_desc),
                        R.drawable.ic_item_bone, 30, 13, 18).withId("bone"));
                break;
            case "fox":
                list.add(new ShopItem(context.getString(R.string.item_berries_name),
                        context.getString(R.string.item_berries_desc),
                        R.drawable.ic_item_berries, 30, 13, 15).withId("berries"));
                break;
        }
        for (ShopItem item : list) {
            item.withFavorite(id);
        }
        return list;
    }

    /** Cherche une espèce avec son id. Renvoie null si elle n'existe pas. */
    public static Species byId(String id) {
        for (Species s : ALL) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return null;
    }

    /** Espèce choisie par le joueur (l'ours par défaut). */
    public static Species current(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                Constants.PREFS_NAME, Context.MODE_PRIVATE);
        String id = prefs.getString(KEY_SPECIES, "bear");
        Species found = byId(id);
        return found != null ? found : ALL[0];
    }

    /** Enregistre l'espèce choisie. */
    public static void save(Context context, Species species) {
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_SPECIES, species.id).apply();
    }
}