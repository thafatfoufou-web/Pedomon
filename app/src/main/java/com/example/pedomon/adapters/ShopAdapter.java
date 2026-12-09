package com.example.pedomon.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pedomon.R;
import com.example.pedomon.models.ShopItem;
import com.example.pedomon.models.Species;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Adapter de la liste des articles de la boutique. */
public class ShopAdapter extends RecyclerView.Adapter<ShopAdapter.ShopViewHolder> {

    /** Appelé quand on appuie sur le bouton Acheter. */
    public interface OnBuyListener {
        void onBuy(ShopItem item);
    }

    private final List<ShopItem> items = new ArrayList<>();
    private final OnBuyListener listener;
    private boolean buying = false;

    /** Copie les articles dans l'adapter. */
    public ShopAdapter(List<ShopItem> shopItems, OnBuyListener listener) {
        items.addAll(shopItems);
        this.listener = listener;
    }

    /** Active ou désactive les boutons pendant un achat. */
    public void setBuying(boolean buying) {
        this.buying = buying;
        if (!items.isEmpty()) {
            notifyItemRangeChanged(0, items.size());
        }
    }

    /** Crée la carte d'un article. */
    @NonNull
    @Override
    public ShopViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shop, parent, false);
        return new ShopViewHolder(view);
    }

    /** Remplit la carte : icône, textes, effets pour l'espèce actuelle, favori et prix. */
    @Override
    public void onBindViewHolder(@NonNull ShopViewHolder holder, int position) {
        ShopItem item = items.get(position);
        Context context = holder.itemView.getContext();
        Species current = Species.current(context);

        holder.icon.setImageResource(item.getIconRes());
        holder.name.setText(item.getName());
        holder.description.setText(item.getDescription());

        float mult = item.multiplierFor(current.id);
        int hunger = Math.round(item.getHungerGain() * mult);
        int happiness = Math.round(item.getHappinessGain() * mult);

        StringBuilder effects = new StringBuilder();
        if (hunger > 0) {
            effects.append(context.getString(R.string.effect_hunger, hunger));
        }
        if (happiness > 0) {
            if (effects.length() > 0) {
                effects.append("  ");
            }
            effects.append(context.getString(R.string.effect_happiness, happiness));
        }
        holder.effect.setText(effects.toString());

        Species favorite = Species.byId(item.getFavoriteOf());
        if (favorite != null) {
            holder.favorite.setText(context.getString(R.string.item_favorite,
                    context.getString(favorite.nameRes)));
            holder.favorite.setTextColor(context.getColor(
                    favorite.id.equals(current.id) ? R.color.secondary_dark
                            : R.color.text_secondary));
            holder.favorite.setVisibility(View.VISIBLE);
        } else {
            holder.favorite.setVisibility(View.GONE);
        }

        holder.buyButton.setText(context.getString(R.string.buy_price, item.getPrice()));
        holder.buyButton.setEnabled(!buying);
        holder.buyButton.setOnClickListener(v -> {
            if (!buying) {
                listener.onBuy(item);
            }
        });
    }

    /** Nombre d'articles dans la liste. */
    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ShopViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView description;
        final TextView effect;
        final TextView favorite;
        final MaterialButton buyButton;

        ShopViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.itemIcon);
            name = itemView.findViewById(R.id.itemName);
            description = itemView.findViewById(R.id.itemDescription);
            effect = itemView.findViewById(R.id.itemEffect);
            favorite = itemView.findViewById(R.id.itemFavorite);
            buyButton = itemView.findViewById(R.id.buyButton);
        }
    }
}