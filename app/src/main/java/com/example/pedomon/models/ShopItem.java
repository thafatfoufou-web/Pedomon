package com.example.pedomon.models;

/**
 * Un article de la boutique. Son effet s'applique quand on le donne au compagnon depuis
 * l'inventaire.
 */
public class ShopItem {

    private final String name;
    private final String description;
    private final int iconRes;
    private final int price;
    private final int hungerGain;
    private final int happinessGain;
    private String id = null;
    private String favoriteOf = null;

    /** Crée un article avec son icône, son prix et ses gains de faim et de bonheur. */
    public ShopItem(String name, String description, int iconRes, int price,
                    int hungerGain, int happinessGain) {
        this.name = name;
        this.description = description;
        this.iconRes = iconRes;
        this.price = price;
        this.hungerGain = hungerGain;
        this.happinessGain = happinessGain;
    }

    /** Donne un id à l'article (il sert pour l'inventaire). */
    public ShopItem withId(String id) {
        this.id = id;
        return this;
    }

    public String getId() {
        return id;
    }

    /** Indique l'espèce pour qui l'effet est doublé. */
    public ShopItem withFavorite(String speciesId) {
        this.favoriteOf = speciesId;
        return this;
    }

    public String getFavoriteOf() {
        return favoriteOf;
    }

    /** 2 pour l'espèce favorite, 1 pour les autres. */
    public float multiplierFor(String speciesId) {
        return favoriteOf != null && favoriteOf.equals(speciesId) ? 2f : 1f;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getPrice() {
        return price;
    }

    public int getHungerGain() {
        return hungerGain;
    }

    public int getHappinessGain() {
        return happinessGain;
    }
}