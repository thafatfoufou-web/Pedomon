package com.example.pedomon.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pedomon.R;
import com.example.pedomon.database.StepHistoryEntity;
import com.example.pedomon.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    private final List<StepHistoryEntity> items = new ArrayList<>();

    public void setItems(List<StepHistoryEntity> history) {
        int oldSize = items.size();
        items.clear();
        if (oldSize > 0) {
            notifyItemRangeRemoved(0, oldSize);
        }
        if (history != null) {
            items.addAll(history);
        }
        if (!items.isEmpty()) {
            notifyItemRangeInserted(0, items.size());
        }
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        StepHistoryEntity item = items.get(position);
        holder.date.setText(DateUtils.formatForDisplay(item.getDate()));
        holder.steps.setText(holder.itemView.getContext()
                .getString(R.string.steps_format, item.getSteps()));
        holder.coins.setText(holder.itemView.getContext()
                .getString(R.string.history_coins, item.getCoinsEarned()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        final TextView date;
        final TextView steps;
        final TextView coins;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            date = itemView.findViewById(R.id.dateText);
            steps = itemView.findViewById(R.id.stepsText);
            coins = itemView.findViewById(R.id.coinsText);
        }
    }
}
