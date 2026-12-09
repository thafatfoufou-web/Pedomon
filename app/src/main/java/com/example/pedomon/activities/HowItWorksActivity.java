package com.example.pedomon.activities;

import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.pedomon.R;
import com.example.pedomon.utils.Constants;
import com.google.android.material.appbar.MaterialToolbar;

/** Écran qui explique comment marche le jeu. */
public class HowItWorksActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;

    /** Crée l'écran d'explication. */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_how_it_works);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        updateLocalizedTexts();
    }

    /** Remet les textes à jour quand la langue change. */
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateLocalizedTexts();
    }

    /** Remplit les textes. Les chiffres viennent de Constants pour rester justes. */
    private void updateLocalizedTexts() {
        toolbar.setTitle(R.string.how_title);
        setText(R.id.howHeroTitle, R.string.how_hero_title);
        setText(R.id.howHeroDescription, R.string.how_hero_description);
        setText(R.id.howConversionLabel, R.string.how_conversion_label);
        setText(R.id.howConversionValue, getString(
                R.string.how_conversion_value, Constants.STEPS_PER_COIN));
        setText(R.id.howDailyLimit, getString(
                R.string.how_daily_limit, Constants.DAILY_COIN_CAP));
        setText(R.id.howJourneyTitle, R.string.how_journey_title);
        setText(R.id.howWalkTitle, R.string.how_step_walk_title);
        setText(R.id.howWalkBody, R.string.how_step_walk_body);
        setText(R.id.howEarnTitle, R.string.how_step_earn_title);
        setText(R.id.howEarnBody, getString(
                R.string.how_step_earn_body, Constants.STEPS_PER_COIN));
        setText(R.id.howCareTitle, R.string.how_step_care_title);
        setText(R.id.howCareBody, R.string.how_step_care_body);
        setText(R.id.howTipTitle, R.string.how_tip);
        setText(R.id.howTipBody, R.string.how_tip_body);
    }

    /** Met un texte à partir d'une ressource. */
    private void setText(int viewId, int stringId) {
        ((TextView) findViewById(viewId)).setText(stringId);
    }

    /** Met un texte déjà construit. */
    private void setText(int viewId, CharSequence text) {
        ((TextView) findViewById(viewId)).setText(text);
    }
}
