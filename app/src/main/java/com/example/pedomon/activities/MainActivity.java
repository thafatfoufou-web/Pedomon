package com.example.pedomon.activities;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.pedomon.R;
import com.example.pedomon.database.PetEntity;
import com.example.pedomon.repository.PedomonRepository;
import com.example.pedomon.services.StepTrackingService;
import com.example.pedomon.utils.Constants;
import com.example.pedomon.utils.PetRules;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private PedomonRepository repository;
    private SharedPreferences preferences;

    private TextView stepsValue;
    private TextView coinsValue;
    private TextView dailyEarned;
    private ProgressBar dailyProgress;
    private ImageView petImage;
    private TextView petName;
    private TextView petState;
    private TextView petMessage;
    private ProgressBar hungerBar;
    private ProgressBar happinessBar;
    private MaterialButton removePetButton;
    private MaterialButton trackingButton;
    private TextView trackingStatus;

    private boolean sensorAvailable = true;
    private boolean petDialogShowing = false;
    private boolean sensorDialogShowing = false;
    private boolean receiverRegistered = false;
    private boolean pendingTrackingStart = false;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (!pendingTrackingStart) {
                            return;
                        }
                        pendingTrackingStart = false;
                        if (hasTrackingPermissions()) {
                            startTrackingService();
                        } else {
                            Toast.makeText(this, R.string.permissions_missing_message,
                                    Toast.LENGTH_LONG).show();
                            setTrackingEnabled(false);
                        }
                    });

    private final BroadcastReceiver stepReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Constants.ACTION_STEP_UPDATE.equals(action)) {
                int steps = intent.getIntExtra(Constants.EXTRA_STEPS, -1);
                int coins = intent.getIntExtra(Constants.EXTRA_COINS, -1);
                int earned = intent.getIntExtra(Constants.EXTRA_DAILY_EARNED, -1);
                if (steps >= 0) {
                    stepsValue.setText(String.valueOf(steps));
                }
                if (coins >= 0) {
                    coinsValue.setText(getString(R.string.balance_format, coins));
                }
                if (earned >= 0) {
                    updateDailyProgress(earned);
                }
            } else if (Constants.ACTION_TRACKING_ERROR.equals(action)) {
                String error = intent.getStringExtra(Constants.EXTRA_ERROR);
                Toast.makeText(MainActivity.this,
                        getString(R.string.tracking_error, error == null ? "" : error),
                        Toast.LENGTH_LONG).show();
                setTrackingEnabled(false);
            } else if (Constants.ACTION_SENSOR_MISSING.equals(action)) {
                showSensorMissingDialog();
                setTrackingEnabled(false);
            } else if (Constants.ACTION_TRACKING_STATE.equals(action)) {
                boolean running = intent.getBooleanExtra(Constants.EXTRA_TRACKING_RUNNING, false);
                setTrackingEnabled(running);
            }
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = PedomonRepository.getInstance(this);
        preferences = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);

        stepsValue = findViewById(R.id.stepsValue);
        coinsValue = findViewById(R.id.coinsValue);
        dailyEarned = findViewById(R.id.dailyEarned);
        dailyProgress = findViewById(R.id.dailyProgress);
        petImage = findViewById(R.id.petImage);
        petName = findViewById(R.id.petName);
        petState = findViewById(R.id.petState);
        petMessage = findViewById(R.id.petMessage);
        hungerBar = findViewById(R.id.hungerBar);
        happinessBar = findViewById(R.id.happinessBar);
        removePetButton = findViewById(R.id.removePetButton);
        trackingButton = findViewById(R.id.trackingButton);
        trackingStatus = findViewById(R.id.trackingStatus);

        dailyProgress.setMax(Constants.DAILY_COIN_CAP);

        checkSensor();

        trackingButton.setOnClickListener(v -> {
            if (StepTrackingService.isRunning) {
                stopTracking();
            } else {
                startTracking();
            }
        });

        findViewById(R.id.shopButton).setOnClickListener(v ->
                startActivity(new Intent(this, ShopActivity.class)));
        findViewById(R.id.historyButton).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.settingsButton).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        removePetButton.setOnClickListener(v -> confirmRemovePet());
        findViewById(R.id.howItWorksButton).setOnClickListener(v ->
                startActivity(new Intent(this, HowItWorksActivity.class)));

        updateTrackingUi(preferences.getBoolean(Constants.KEY_TRACKING_ENABLED, false));
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Constants.ACTION_STEP_UPDATE);
        filter.addAction(Constants.ACTION_TRACKING_ERROR);
        filter.addAction(Constants.ACTION_SENSOR_MISSING);
        filter.addAction(Constants.ACTION_TRACKING_STATE);
        ContextCompat.registerReceiver(this, stepReceiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
        receiverRegistered = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLocalizedTexts();
        refreshAll();
        boolean running = StepTrackingService.isRunning;
        if (!running) {
            preferences.edit().putBoolean(Constants.KEY_TRACKING_ENABLED, false).apply();
        }
        updateTrackingUi(running);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateLocalizedTexts();
        refreshAll();
    }

    private void updateLocalizedTexts() {
        ((MaterialButton) findViewById(R.id.howItWorksButton))
                .setText(R.string.how_it_works);
        ((TextView) findViewById(R.id.hungerLabel)).setText(R.string.pet_hunger);
        ((TextView) findViewById(R.id.happinessLabel)).setText(R.string.pet_happiness);
        removePetButton.setText(R.string.remove_pet);
        ((MaterialButton) findViewById(R.id.shopButton)).setText(R.string.open_shop);
        ((MaterialButton) findViewById(R.id.historyButton)).setText(R.string.history);
        ((MaterialButton) findViewById(R.id.settingsButton)).setText(R.string.settings);
        updateTrackingUi(StepTrackingService.isRunning);
    }

    @Override
    protected void onStop() {
        if (receiverRegistered) {
            unregisterReceiver(stepReceiver);
            receiverRegistered = false;
        }
        super.onStop();
    }

    private void checkSensor() {
        SensorManager manager = (SensorManager) getSystemService(SENSOR_SERVICE);
        sensorAvailable = manager != null
                && manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
        if (!sensorAvailable) {
            trackingButton.setEnabled(false);
            showSensorMissingDialog();
        }
    }

    private void showSensorMissingDialog() {
        if (sensorDialogShowing || isFinishing()) {
            return;
        }
        sensorDialogShowing = true;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sensor_missing_title)
                .setMessage(R.string.sensor_missing_message)
                .setPositiveButton(R.string.close, (dialog, which) -> sensorDialogShowing = false)
                .setCancelable(false)
                .show();
    }

    private String[] missingTrackingPermissions() {
        List<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        return permissions.toArray(new String[0]);
    }

    private boolean hasTrackingPermissions() {
        return missingTrackingPermissions().length == 0;
    }

    private void startTracking() {
        if (!sensorAvailable) {
            showSensorMissingDialog();
            return;
        }
        if (StepTrackingService.isRunning) {
            return;
        }
        String[] permissions = missingTrackingPermissions();
        if (permissions.length > 0) {
            pendingTrackingStart = true;
            permissionLauncher.launch(permissions);
            return;
        }
        startTrackingService();
    }

    private void startTrackingService() {
        try {
            Intent intent = new Intent(this, StepTrackingService.class);
            intent.setAction(StepTrackingService.ACTION_START);
            ContextCompat.startForegroundService(this, intent);
            setTrackingEnabled(true);
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.tracking_error,
                    e.getMessage() == null ? "" : e.getMessage()), Toast.LENGTH_LONG).show();
            setTrackingEnabled(false);
        }
    }

    private void stopTracking() {
        Intent intent = new Intent(this, StepTrackingService.class);
        intent.setAction(StepTrackingService.ACTION_STOP);
        startService(intent);
        setTrackingEnabled(false);
    }

    private void setTrackingEnabled(boolean enabled) {
        preferences.edit().putBoolean(Constants.KEY_TRACKING_ENABLED, enabled).apply();
        updateTrackingUi(enabled);
    }

    private void updateTrackingUi(boolean enabled) {
        if (enabled) {
            trackingButton.setText(R.string.stop_tracking);
            trackingStatus.setText(R.string.tracking_active);
            trackingStatus.setTextColor(getColor(R.color.success));
        } else {
            trackingButton.setText(R.string.start_tracking);
            trackingStatus.setText(R.string.tracking_inactive);
            trackingStatus.setTextColor(getColor(R.color.text_secondary));
        }
    }

    private void refreshAll() {
        repository.getTodaySummary(summary -> {
            if (summary == null) {
                return;
            }
            stepsValue.setText(String.valueOf(summary.steps));
            coinsValue.setText(getString(R.string.balance_format, summary.balance));
            updateDailyProgress(summary.coinsEarned);
        });

        repository.getPet(pet -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (pet == null) {
                removePetButton.setVisibility(View.GONE);
                showCreatePetDialog();
            } else {
                displayPet(pet);
            }
        });
    }

    private void updateDailyProgress(int earned) {
        if (earned >= Constants.DAILY_COIN_CAP) {
            dailyEarned.setText(R.string.daily_cap_reached);
        } else {
            dailyEarned.setText(getString(R.string.daily_earned_format,
                    earned, Constants.DAILY_COIN_CAP));
        }
        dailyProgress.setProgress(Math.min(earned, Constants.DAILY_COIN_CAP));
    }

    private void displayPet(PetEntity pet) {
        removePetButton.setVisibility(View.VISIBLE);
        petName.setText(pet.getName());
        hungerBar.setProgress(Math.round(pet.getHunger()));
        happinessBar.setProgress(Math.round(pet.getHappiness()));

        String state = PetRules.getState(pet.getHunger(), pet.getHappiness());
        if (PetRules.STATE_HAPPY.equals(state)) {
            petImage.setImageResource(R.drawable.pet_happy);
            petState.setText(R.string.pet_happy);
            petMessage.setText(R.string.pet_happy_message);
            petImage.setContentDescription(getString(R.string.pet_happy));
        } else if (PetRules.STATE_HUNGRY.equals(state)) {
            petImage.setImageResource(R.drawable.pet_hungry);
            petState.setText(R.string.pet_hungry);
            petMessage.setText(R.string.pet_hungry_message);
            petImage.setContentDescription(getString(R.string.pet_hungry));
        } else {
            petImage.setImageResource(R.drawable.pet_sad);
            petState.setText(R.string.pet_sad);
            petMessage.setText(R.string.pet_sad_message);
            petImage.setContentDescription(getString(R.string.pet_sad));
        }
    }

    private void confirmRemovePet() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.remove_pet_title)
                .setMessage(R.string.remove_pet_message)
                .setNegativeButton(R.string.close, null)
                .setPositiveButton(R.string.remove_pet_confirm,
                        (dialog, which) -> repository.removePet(success -> {
                            if (Boolean.TRUE.equals(success)) {
                                Toast.makeText(this, R.string.remove_pet_success,
                                        Toast.LENGTH_SHORT).show();
                                refreshAll();
                            }
                        }))
                .show();
    }

    private void showCreatePetDialog() {
        if (petDialogShowing || isFinishing()) {
            return;
        }
        petDialogShowing = true;

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_pet_name, null);
        TextInputLayout nameLayout = view.findViewById(R.id.nameLayout);
        TextInputEditText nameInput = view.findViewById(R.id.nameInput);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.pet_name_title)
                .setView(view)
                .setPositiveButton(R.string.pet_create, null)
                .setCancelable(false)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = nameInput.getText() == null
                            ? "" : nameInput.getText().toString().trim();
                    if (name.isEmpty()) {
                        nameLayout.setError(getString(R.string.pet_name_error));
                        return;
                    }
                    nameLayout.setError(null);
                    repository.createPet(name, pet -> {
                        dialog.dismiss();
                        petDialogShowing = false;
                        if (pet != null) {
                            Toast.makeText(this,
                                    getString(R.string.pet_create_welcome, pet.getName()),
                                    Toast.LENGTH_SHORT).show();
                            displayPet(pet);
                        }
                        refreshAll();
                    });
                }));

        dialog.setOnDismissListener(d -> petDialogShowing = false);
        dialog.show();
    }
}
