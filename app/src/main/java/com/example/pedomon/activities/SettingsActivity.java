package com.example.pedomon.activities;

import android.content.res.ColorStateList;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.pedomon.PedomonApplication;
import com.example.pedomon.R;
import com.example.pedomon.utils.AudioSettings;
import com.example.pedomon.utils.Constants;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Réglages : sensibilité, intervalle entre les pas, langue, sons et musique. */
public class SettingsActivity extends AppCompatActivity {

    private static final float THRESHOLD_MIN = 0.5f;
    private static final float THRESHOLD_STEP = 0.1f;
    private static final int INTERVAL_STEP = 10;

    private SharedPreferences preferences;
    private SeekBar thresholdSeek;
    private SeekBar intervalSeek;
    private TextView thresholdValue;
    private TextView intervalValue;
    private MaterialButtonToggleGroup languageToggle;
    private MaterialButton frenchButton;
    private MaterialButton englishButton;
    private MaterialToolbar toolbar;
    private TextView aboutText;
    private MaterialButton saveButton;

    /** Crée l'écran : charge les réglages enregistrés et branche les contrôles. */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        preferences = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        thresholdSeek = findViewById(R.id.thresholdSeek);
        intervalSeek = findViewById(R.id.intervalSeek);
        thresholdValue = findViewById(R.id.thresholdValue);
        intervalValue = findViewById(R.id.intervalValue);
        aboutText = findViewById(R.id.aboutText);
        saveButton = findViewById(R.id.saveButton);
        languageToggle = findViewById(R.id.languageToggle);
        frenchButton = findViewById(R.id.languageFrench);
        englishButton = findViewById(R.id.languageEnglish);

        String language = preferences.getString(
                Constants.KEY_LANGUAGE, Constants.LANGUAGE_FRENCH);
        languageToggle.check(Constants.LANGUAGE_FRENCH.equals(language)
                ? R.id.languageFrench : R.id.languageEnglish);
        updateLanguageToggleColors(languageToggle.getCheckedButtonId());
        languageToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            updateLanguageToggleColors(checkedId);
            String selectedLanguage = checkedId == R.id.languageEnglish
                    ? Constants.LANGUAGE_ENGLISH : Constants.LANGUAGE_FRENCH;
            if (selectedLanguage.equals(preferences.getString(
                    Constants.KEY_LANGUAGE, Constants.LANGUAGE_FRENCH))) {
                return;
            }
            preferences.edit().putString(Constants.KEY_LANGUAGE, selectedLanguage).apply();
            PedomonApplication.applyLanguage(this);
        });

        updateLocalizedTexts();

        float threshold = preferences.getFloat(Constants.KEY_STEP_THRESHOLD,
                Constants.DEFAULT_STEP_THRESHOLD);
        int interval = preferences.getInt(Constants.KEY_MIN_STEP_INTERVAL,
                Constants.DEFAULT_MIN_STEP_INTERVAL);

        thresholdSeek.setProgress(Math.round((threshold - THRESHOLD_MIN) / THRESHOLD_STEP));
        int intervalProgress = (interval - Constants.MIN_CADENCE_INTERVAL_MS) / INTERVAL_STEP;
        if (intervalProgress < 0) {
            intervalProgress = 0;
        }
        if (intervalProgress > intervalSeek.getMax()) {
            intervalProgress = intervalSeek.getMax();
        }
        intervalSeek.setProgress(intervalProgress);

        updateThresholdLabel();
        updateIntervalLabel();

        thresholdSeek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateThresholdLabel();
            }
        });
        intervalSeek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateIntervalLabel();
            }
        });

        saveButton.setOnClickListener(v -> saveSettings());

        MaterialSwitch soundSwitch = findViewById(R.id.soundSwitch);
        MaterialSwitch musicSwitch = findViewById(R.id.musicSwitch);
        soundSwitch.setChecked(AudioSettings.isSoundOn(this));
        musicSwitch.setChecked(AudioSettings.isMusicOn(this));
        soundSwitch.setOnCheckedChangeListener((b, on) -> AudioSettings.setSoundOn(this, on));
        musicSwitch.setOnCheckedChangeListener((b, on) -> AudioSettings.setMusicOn(this, on));
    }

    /** Remet les textes à jour quand la langue change. */
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateLocalizedTexts();
    }

    /** Remet tous les textes dans la langue choisie. */
    private void updateLocalizedTexts() {
        toolbar.setTitle(R.string.settings_title);
        ((TextView) findViewById(R.id.thresholdLabel)).setText(R.string.settings_threshold);
        ((TextView) findViewById(R.id.thresholdDescription))
                .setText(R.string.settings_threshold_desc);
        ((TextView) findViewById(R.id.minIntervalLabel))
                .setText(R.string.settings_min_interval);
        ((TextView) findViewById(R.id.intervalDescription))
                .setText(R.string.settings_interval_desc);
        ((TextView) findViewById(R.id.settingsLanguageLabel))
                .setText(R.string.settings_language);
        ((TextView) findViewById(R.id.settingsInfo)).setText(R.string.settings_info);
        aboutText.setText(getString(R.string.settings_about,
                Constants.STEPS_PER_COIN, Constants.DAILY_COIN_CAP));
        saveButton.setText(R.string.settings_save);
        ((TextView) findViewById(R.id.soundSwitch)).setText(R.string.settings_sound);
        ((TextView) findViewById(R.id.musicSwitch)).setText(R.string.settings_music);
        ((TextView) findViewById(R.id.audioNote)).setText(R.string.settings_audio_note);
        updateThresholdLabel();
        updateIntervalLabel();
    }

    /** Colore en orange le bouton de la langue choisie. */
    private void updateLanguageToggleColors(int checkedId) {
        boolean frenchSelected = checkedId == R.id.languageFrench;
        int orange = getColor(R.color.secondary);
        int white = getColor(R.color.surface);
        int selectedText = getColor(R.color.on_primary);
        int unselectedText = getColor(R.color.secondary_dark);

        frenchButton.setBackgroundTintList(ColorStateList.valueOf(
                frenchSelected ? orange : white));
        frenchButton.setTextColor(frenchSelected ? selectedText : unselectedText);
        frenchButton.setStrokeColor(ColorStateList.valueOf(orange));

        englishButton.setBackgroundTintList(ColorStateList.valueOf(
                frenchSelected ? white : orange));
        englishButton.setTextColor(frenchSelected ? unselectedText : selectedText);
        englishButton.setStrokeColor(ColorStateList.valueOf(orange));
    }

    /** Affiche la valeur de sensibilité choisie. */
    private void updateThresholdLabel() {
        float threshold = THRESHOLD_MIN + thresholdSeek.getProgress() * THRESHOLD_STEP;
        thresholdValue.setText(getString(R.string.settings_threshold_value, threshold));
    }

    /** Affiche l'intervalle choisi. */
    private void updateIntervalLabel() {
        int interval = Constants.MIN_CADENCE_INTERVAL_MS
                + intervalSeek.getProgress() * INTERVAL_STEP;
        intervalValue.setText(getString(R.string.settings_interval_value, interval));
    }

    /** Enregistre la sensibilité et l'intervalle. Ils servent au prochain démarrage du suivi. */
    private void saveSettings() {
        float threshold = THRESHOLD_MIN + thresholdSeek.getProgress() * THRESHOLD_STEP;
        int interval = Constants.MIN_CADENCE_INTERVAL_MS
                + intervalSeek.getProgress() * INTERVAL_STEP;

        preferences.edit()
                .putFloat(Constants.KEY_STEP_THRESHOLD, threshold)
                .putInt(Constants.KEY_MIN_STEP_INTERVAL, interval)
                .apply();

        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show();
        if (preferences.getBoolean(Constants.KEY_TRACKING_ENABLED, false)) {
            Toast.makeText(this, R.string.tracking_restart_note, Toast.LENGTH_LONG).show();
        }
    }

    /** Listener de SeekBar vide, pour ne redéfinir que la méthode dont on a besoin. */
    private static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }
}