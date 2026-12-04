package com.example.pedomon.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pedomon.R;
import com.example.pedomon.models.ShopItem;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class ShopAdapter extends RecyclerView.Adapter<ShopAdapter.ShopViewHolder> {

    public interface OnBuyListener {
        void onBuy(ShopItem item);
    }

    private final List<ShopItem> items = new ArrayList<>();
    private final OnBuyListener listener;
    private boolean buying = false;

    public ShopAdapter(List<ShopItem> shopItems, OnBuyListener listener) {
        items.addAll(shopItems);
        this.listener = listener;
    }

    public void setBuying(boolean buying) {
        this.buying = buying;
        if (!items.isEmpty()) {
            notifyItemRangeChanged(0, items.size());
        }
    }

    @NonNull
    @Override
    public ShopViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shop, parent, false);
        return new ShopViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShopViewHolder holder, int position) {
        ShopItem item = items.get(position);
        holder.emoji.setText(item.getEmoji());
        holder.name.setText(item.getName());
        holder.description.setText(item.getDescription());

        StringBuilder effects = new StringBuilder();
        if (item.getHungerGain() > 0) {
            effects.append(holder.itemView.getContext()
                    .getString(R.string.effect_hunger, item.getHungerGain()));
        }
        if (item.getHappinessGain() > 0) {
            if (effects.length() > 0) {
                effects.append("  ");
            }
            effects.append(holder.itemView.getContext()
                    .getString(R.string.effect_happiness, item.getHappinessGain()));
        }
        holder.effect.setText(effects.toString());

        holder.buyButton.setText(holder.itemView.getContext()
                .getString(R.string.buy_price, item.getPrice()));
        holder.buyButton.setEnabled(!buying);
        holder.buyButton.setOnClickListener(v -> {
            if (!buying) {
                listener.onBuy(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ShopViewHolder extends RecyclerView.ViewHolder {
        final TextView emoji;
        final TextView name;
        final TextView description;
        final TextView effect;
        final MaterialButton buyButton;

        ShopViewHolder(@NonNull View itemView) {
            super(itemView);
            emoji = itemView.findViewById(R.id.itemEmoji);
            name = itemView.findViewById(R.id.itemName);
            description = itemView.findViewById(R.id.itemDescription);
            effect = itemView.findViewById(R.id.itemEffect);
            buyButton = itemView.findViewById(R.id.buyButton);
        }
    }
}
