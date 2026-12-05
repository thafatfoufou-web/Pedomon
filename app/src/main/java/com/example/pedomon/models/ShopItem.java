package com.example.pedomon.models;

/**
 * Article disponible dans la boutique.
 * L'effet est appliqué immédiatement au compagnon après l'achat.
 */
public class ShopItem {

    private final String name;
    private final String description;
    private final String emoji;
    private final int iconRes;
    private final int price;
    private final int hungerGain;
    private final int happinessGain;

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