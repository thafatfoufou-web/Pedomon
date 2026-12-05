package com.example.pedomon.activities;
import com.example.pedomon.utils.Inventory;

import android.os.Bundle;
import android.content.res.Configuration;
import android.view.View;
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
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;



public class ShopActivity extends AppCompatActivity {

    private PedomonRepository repository;
    private ShopAdapter adapter;
    private TextView shopBalance;
    private View emptyView;
    private boolean purchasing = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);

        repository = PedomonRepository.getInstance(this);
        shopBalance = findViewById(R.id.shopBalance);
        emptyView = findViewById(R.id.emptyView);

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

        if (items.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLocalizedTexts();
        refreshBalance();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateLocalizedTexts();
    }

    private void updateLocalizedTexts() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.shop_title);
        ((TextView) findViewById(R.id.shopSubtitle)).setText(R.string.shop_subtitle);
        ((TextView) emptyView).setText(R.string.shop_empty);
        adapter.notifyDataSetChanged();
    }

    private void refreshBalance() {
        repository.getTodaySummary(summary -> {
            if (summary != null) {
                shopBalance.setText(getString(R.string.balance_format, summary.balance));
            }
        });
    }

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
                shopBalance.setText(getString(R.string.balance_format, result.newBalance));
                Toast.makeText(this,
                        getString(R.string.purchase_success, item.getName()),
                        Toast.LENGTH_SHORT).show();
            } else if (PedomonRepository.ERROR_INSUFFICIENT_COINS.equals(result.error)) {
                Toast.makeText(this, R.string.insufficient_coins, Toast.LENGTH_SHORT).show();
            } else if (PedomonRepository.ERROR_NO_PET.equals(result.error)) {
                Toast.makeText(this, R.string.need_pet, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.purchase_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }
}