package com.example.pedomon.activities;

import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pedomon.R;
import com.example.pedomon.adapters.ShopAdapter;
import com.example.pedomon.models.ShopItem;
import com.example.pedomon.models.Species;
import com.example.pedomon.repository.PedomonRepository;
import com.example.pedomon.utils.Constants;
import com.example.pedomon.utils.Inventory;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

/** Boutique : on achète des articles avec les PawCoins. */
public class ShopActivity extends AppCompatActivity {

    private PedomonRepository repository;
    private ShopAdapter adapter;
    private TextView shopBalance;
    private boolean purchasing = false;

    /** Crée l'écran et prépare la liste (l'article spécial de l'espèce en premier). */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);

        repository = PedomonRepository.getInstance(this);
        shopBalance = findViewById(R.id.shopBalance);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        Species current = Species.current(this);
        List<ShopItem> items = new ArrayList<>(current.specialItems(this));
        for (Species s : Species.ALL) {
            if (!s.id.equals(current.id)) {
                items.addAll(s.specialItems(this));
            }
        }
        items.addAll(Constants.shopItems(this));

        RecyclerView shopList = findViewById(R.id.shopList);
        shopList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ShopAdapter(items, this::buyItem);
        shopList.setAdapter(adapter);
    }

    /** Remet les textes et le solde à jour. */
    @Override
    protected void onResume() {
        super.onResume();
        updateLocalizedTexts();
        refreshBalance();
    }

    /** Remet les textes à jour quand la langue change. */
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateLocalizedTexts();
    }

    /** Remet les textes dans la langue choisie et redessine la liste. */
    private void updateLocalizedTexts() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.shop_title);
        ((TextView) findViewById(R.id.shopSubtitle)).setText(R.string.shop_subtitle);
        adapter.notifyDataSetChanged();
    }

    /** Relit le solde de PawCoins. */
    private void refreshBalance() {
        repository.getTodaySummary(summary -> {
            if (summary != null) {
                shopBalance.setText(getString(R.string.balance_format, summary.balance));
            }
        });
    }

    /** Achète un article. Les boutons sont bloqués pendant l'achat pour éviter un double clic. */
    private void buyItem(ShopItem item) {
        if (purchasing) {
            return;
        }
        purchasing = true;
        adapter.setBuying(true);

        repository.purchase(item, result -> {
            purchasing = false;
            adapter.setBuying(false);

            if (result == null) {
                Toast.makeText(this, R.string.purchase_failed, Toast.LENGTH_SHORT).show();
                return;
            }

            if (result.success) {
                Inventory.add(this, item.getId());
                shopBalance.setText(getString(R.string.balance_format, result.newBalance));
                Toast.makeText(this,
                        getString(R.string.purchase_success, item.getName()),
                        Toast.LENGTH_SHORT).show();
            } else if (PedomonRepository.ERROR_INSUFFICIENT_COINS.equals(result.error)) {
                Toast.makeText(this, R.string.insufficient_coins, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.purchase_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }
}