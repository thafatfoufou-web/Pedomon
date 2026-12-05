package com.example.pedomon.models;

/**
 * Article disponible dans la boutique.
 * L'effet est appliqué quand l'article est donné au compagnon depuis l'inventaire.
 */
public class ShopItem {

    private final String name;
    private final String description;
    private final String emoji;
    private final int iconRes;
    private final int price;
    private final int hungerGain;
    private final int happinessGain;
    private String id = null;
    private String favoriteOf = null;

    public ShopItem(String name, String description, String emoji, int price,
                    int hungerGain, int happinessGain) {
        this.name = name;
        this.description = description;
        this.emoji = emoji;
        this.iconRes = 0;
        this.price = price;
        this.hungerGain = hungerGain;
        this.happinessGain = happinessGain;
    }

    public ShopItem(String name, String description, int iconRes, int price,
                    int hungerGain, int happinessGain) {
        this.name = name;
        this.description = description;
        this.emoji = "";
        this.iconRes = iconRes;
        this.price = price;
        this.hungerGain = hungerGain;
        this.happinessGain = happinessGain;
    }

    public ShopItem withId(String id) {
        this.id = id;
        return this;
    }

    public String getId() {
        return id;
    }

    /** Indique l'animal pour qui cet article a un effet doublé. */
    public ShopItem withFavorite(String speciesId) {
        this.favoriteOf = speciesId;
        return this;
    }

    public String getFavoriteOf() {
        return favoriteOf;
    }

    /** 2 pour l'animal favori, 1 pour les autres. */
    public float multiplierFor(String speciesId) {
        return favoriteOf != null && favoriteOf.equals(speciesId) ? 2f : 1f;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getEmoji() {
        return emoji;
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