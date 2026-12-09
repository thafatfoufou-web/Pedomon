package com.example.pedomon.activities;

import android.os.Bundle;
import android.content.res.Configuration;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pedomon.R;
import com.example.pedomon.adapters.HistoryAdapter;
import com.example.pedomon.repository.PedomonRepository;
import com.google.android.material.appbar.MaterialToolbar;

/** Historique : une carte par jour avec les pas et les PawCoins gagnés. */
public class HistoryActivity extends AppCompatActivity {

    private HistoryAdapter adapter;
    private View emptyView;

    /** Crée l'écran et charge l'historique. */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        emptyView = findViewById(R.id.emptyView);
        RecyclerView historyList = findViewById(R.id.historyList);
        historyList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter();
        historyList.setAdapter(adapter);

        PedomonRepository.getInstance(this).getHistory(history -> {
            adapter.setItems(history);
            emptyView.setVisibility(history == null || history.isEmpty()
                    ? View.VISIBLE : View.GONE);
        });
    }

    /** Remet les textes à jour quand la langue change. */
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.history_title);
        ((TextView) emptyView).setText(R.string.history_empty);
        adapter.notifyDataSetChanged();
    }
}
