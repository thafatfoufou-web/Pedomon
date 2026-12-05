package com.example.pedomon.activities;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.pedomon.R;
import com.example.pedomon.database.PetEntity;
import com.example.pedomon.models.ShopItem;
import com.example.pedomon.models.Species;
import com.example.pedomon.repository.PedomonRepository;
import com.example.pedomon.services.PetAlertWorker;
import com.example.pedomon.services.StepTrackingService;
import com.example.pedomon.utils.BatteryHelper;
import com.example.pedomon.utils.Constants;
import com.example.pedomon.utils.Inventory;
import com.example.pedomon.utils.MusicPlayer;
import com.example.pedomon.utils.PetRules;
import com.example.pedomon.utils.Petting;
import com.example.pedomon.utils.SoundEffects;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private PedomonRepository repository;
    private SharedPreferences preferences;

    private TextView stepsValue;
    private TextView coinsValue;
    private TextView dailyEarned;
    private ProgressBar dailyProgress;
    private FrameLayout petContainer;
    private final Random random = new Random();
    private boolean tiredHintShown = false;
    private ObjectAnimator idleAnimator;
    private ObjectAnimator zzzAnimator;
    private TextView zzzView;
    private ImageView petImage;
    private TextView petName;
    private TextView petState;
    private TextView petMessage;
    private TextView petTrait;
    private ProgressBar hungerBar;
    private ProgressBar happinessBar;
    private MaterialButton removePetButton;
    private MaterialButton trackingButton;
    private TextView trackingStatus;

    private PetEntity currentPet;

    private boolean sensorAvailable = true;
    private boolean petDialogShowing = false;
    private boolean speciesDialogShowing = false;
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

    private final ActivityResultLauncher<String> notificationLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> { });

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
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        repository = PedomonRepository.getInstance(this);
        preferences = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);

        stepsValue = findViewById(R.id.stepsValue);
        coinsValue = findViewById(R.id.coinsValue);
        dailyEarned = findViewById(R.id.dailyEarned);
        dailyProgress = findViewById(R.id.dailyProgress);
        petContainer = findViewById(R.id.petContainer);
        petImage = findViewById(R.id.petImage);
        petName = findViewById(R.id.petName);
        petState = findViewById(R.id.petState);
        petMessage = findViewById(R.id.petMessage);
        petTrait = findViewById(R.id.petTrait);
        hungerBar = findViewById(R.id.hungerBar);
        happinessBar = findViewById(R.id.happinessBar);
        removePetButton = findViewById(R.id.removePetButton);
        trackingButton = findViewById(R.id.trackingButton);
        trackingStatus = findViewById(R.id.trackingStatus);

        dailyProgress.setMax(Constants.DAILY_COIN_CAP);

        petContainer.setOnClickListener(v -> petPet());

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
        findViewById(R.id.inventoryButton).setOnClickListener(v -> showInventoryDialog());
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
        SoundEffects.load(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        MusicPlayer.start(this);
        NotificationManagerCompat.from(this).cancel(PetAlertWorker.NOTIFICATION_ID);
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
        ((MaterialButton) findViewById(R.id.inventoryButton)).setText(R.string.inventory);
        ((MaterialButton) findViewById(R.id.shopButton)).setText(R.string.open_shop);
        ((MaterialButton) findViewById(R.id.historyButton)).setText(R.string.history);
        ((MaterialButton) findViewById(R.id.settingsButton)).setText(R.string.settings);
        updateTrackingUi(StepTrackingService.isRunning);
    }

    @Override
    protected void onStop() {
        MusicPlayer.stop();
        SoundEffects.release();
        stopIdleAnimation();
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
            boolean eco = BatteryHelper.mode(this) != BatteryHelper.NORMAL;
            trackingStatus.setText(eco ? R.string.tracking_active_eco : R.string.tracking_active);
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
                showPickSpeciesDialog();
            } else {
                displayPet(pet);
                askNotificationPermissionOnce();
            }
        });
    }

    private void askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (preferences.getBoolean("notif_asked", false)) {
            return;
        }
        preferences.edit().putBoolean("notif_asked", true).apply();
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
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
        currentPet = pet;
        removePetButton.setVisibility(View.VISIBLE);
        petName.setText(pet.getName());
        hungerBar.setProgress(Math.round(pet.getHunger()));
        happinessBar.setProgress(Math.round(pet.getHappiness()));

        Species species = Species.current(this);
        String state = PetRules.getState(pet.getHunger(), pet.getHappiness());
        boolean sleeping = PetRules.STATE_HAPPY.equals(state) && isNight();
        int image;
        int stateRes;
        int messageRes;
        if (PetRules.STATE_HAPPY.equals(state)) {
            image = species.happy;
            stateRes = sleeping ? R.string.pet_sleeping : R.string.pet_happy;
            messageRes = sleeping ? R.string.pet_sleeping_message : R.string.pet_happy_message;
        } else if (PetRules.STATE_HUNGRY.equals(state)) {
            image = species.hungry;
            stateRes = R.string.pet_hungry;
            messageRes = R.string.pet_hungry_message;
        } else {
            image = species.sad;
            stateRes = R.string.pet_sad;
            messageRes = R.string.pet_sad_message;
        }

        petImage.setImageResource(image);
        petState.setText(stateRes);
        petMessage.setText(messageRes);
        petTrait.setText(species.traitRes);
        petContainer.setContentDescription(getString(stateRes));
        updateIdleAnimation(state, sleeping);
    }

    private boolean isNight() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 22 || hour < 7;
    }

    /** Petit balancement permanent, arrêté quand l'écran n'est plus visible. */
    private void updateIdleAnimation(String state, boolean sleeping) {
        stopIdleAnimation();
        float density = getResources().getDisplayMetrics().density;
        float amplitude;
        long duration;
        if (sleeping) {
            amplitude = 2f;
            duration = 3600;
        } else if (PetRules.STATE_SAD.equals(state)) {
            amplitude = 1.5f;
            duration = 3200;
        } else if (PetRules.STATE_HUNGRY.equals(state)) {
            amplitude = 3f;
            duration = 1300;
        } else {
            amplitude = 4f;
            duration = 2000;
        }
        idleAnimator = ObjectAnimator.ofFloat(petImage, View.TRANSLATION_Y,
                0f, -amplitude * density);
        idleAnimator.setDuration(duration);
        idleAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        idleAnimator.setRepeatMode(ObjectAnimator.REVERSE);
        idleAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        idleAnimator.start();

        petImage.setAlpha(sleeping ? 0.8f : 1f);
        if (sleeping) {
            showZzz(density);
        }
    }

    private void showZzz(float density) {
        if (zzzView == null) {
            zzzView = new TextView(this);
            zzzView.setText("Zzz");
            zzzView.setTextSize(16);
            zzzView.setTypeface(null, Typeface.BOLD);
            zzzView.setTextColor(getColor(R.color.secondary_dark));
            zzzView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.END);
            params.topMargin = (int) (4 * density);
            params.rightMargin = (int) (4 * density);
            petContainer.addView(zzzView, params);
        }
        zzzView.setVisibility(View.VISIBLE);
        zzzAnimator = ObjectAnimator.ofFloat(zzzView, View.ALPHA, 0.1f, 1f);
        zzzAnimator.setDuration(1500);
        zzzAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        zzzAnimator.setRepeatMode(ObjectAnimator.REVERSE);
        zzzAnimator.start();
    }

    private void stopIdleAnimation() {
        if (idleAnimator != null) {
            idleAnimator.cancel();
            idleAnimator = null;
        }
        if (zzzAnimator != null) {
            zzzAnimator.cancel();
            zzzAnimator = null;
        }
        if (zzzView != null) {
            zzzView.setVisibility(View.GONE);
        }
        petImage.setTranslationY(0f);
        petImage.setAlpha(1f);
    }

    private void bouncePet() {
        petImage.animate().cancel();
        petImage.animate().scaleX(1.12f).scaleY(1.12f).setDuration(100)
                .withEndAction(() -> petImage.animate()
                        .scaleX(1f).scaleY(1f).setDuration(100).start())
                .start();
    }

    private void petPet() {
        bouncePet();
        petContainer.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        if (currentPet == null) {
            return;
        }
        if (Petting.consume(this)) {
            tiredHintShown = false;
            spawnHeart();
            SoundEffects.play(this, Species.current(this).id);
            repository.petPet(Petting.HAPPINESS_PER_PET, pet -> {
                if (pet != null && !isFinishing() && !isDestroyed()) {
                    displayPet(pet);
                }
            });
        } else if (!tiredHintShown) {
            tiredHintShown = true;
            Toast.makeText(this, R.string.pet_tired, Toast.LENGTH_SHORT).show();
        }
    }

    private void spawnHeart() {
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (22 * density);
        ImageView heart = new ImageView(this);
        heart.setImageResource(R.drawable.ic_heart);
        heart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                size, size, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        params.topMargin = (int) (45 * density);
        petContainer.addView(heart, params);

        heart.setTranslationX((random.nextFloat() - 0.5f) * 50 * density);
        heart.animate().translationY(-45 * density).alpha(0f).setDuration(700)
                .withEndAction(() -> petContainer.removeView(heart))
                .start();
    }

    private String effectText(ShopItem item, Species species) {
        float mult = item.multiplierFor(species.id);
        int hunger = Math.round(item.getHungerGain() * mult);
        int happiness = Math.round(item.getHappinessGain() * mult);
        StringBuilder text = new StringBuilder();
        if (hunger > 0) {
            text.append(getString(R.string.effect_hunger, hunger));
        }
        if (happiness > 0) {
            if (text.length() > 0) {
                text.append("  ");
            }
            text.append(getString(R.string.effect_happiness, happiness));
        }
        return text.toString();
    }

    private void showInventoryDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_inventory, null);
        LinearLayout list = view.findViewById(R.id.inventoryList);
        TextView empty = view.findViewById(R.id.inventoryEmpty);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.inventory)
                .setView(view)
                .setNegativeButton(R.string.close, null)
                .create();

        Species species = Species.current(this);
        List<ShopItem> owned = Inventory.owned(this);
        empty.setVisibility(owned.isEmpty() ? View.VISIBLE : View.GONE);

        for (ShopItem item : owned) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_inventory, list, false);
            ((ImageView) row.findViewById(R.id.invIcon)).setImageResource(item.getIconRes());
            ((TextView) row.findViewById(R.id.invName)).setText(item.getName());
            ((TextView) row.findViewById(R.id.invEffect)).setText(effectText(item, species));
            ((TextView) row.findViewById(R.id.invCount))
                    .setText("x" + Inventory.count(this, item.getId()));
            row.findViewById(R.id.giveButton).setOnClickListener(v -> {
                dialog.dismiss();
                giveItem(item);
            });
            list.addView(row);
        }
        dialog.show();
    }

    private void giveItem(ShopItem item) {
        if (currentPet == null) {
            Toast.makeText(this, R.string.need_pet, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Inventory.remove(this, item.getId())) {
            return;
        }
        repository.useItem(item, pet -> {
            if (pet == null) {
                Inventory.add(this, item.getId()); // rien n'a été donné : on rend l'article
                return;
            }
            if (isFinishing() || isDestroyed()) {
                return;
            }
            displayPet(pet);
            bouncePet();
            spawnHeart();
            Toast.makeText(this, getString(R.string.item_used,
                    item.getName(), pet.getName()), Toast.LENGTH_SHORT).show();
        });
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

    private void showPickSpeciesDialog() {
        if (speciesDialogShowing || petDialogShowing || isFinishing()) {
            return;
        }
        speciesDialogShowing = true;

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_pick_species, null);
        LinearLayout list = view.findViewById(R.id.speciesList);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.pick_species_title)
                .setView(view)
                .setCancelable(false)
                .create();

        for (Species species : Species.ALL) {
            View card = LayoutInflater.from(this).inflate(R.layout.item_species, list, false);
            ((ImageView) card.findViewById(R.id.speciesImage)).setImageResource(species.happy);
            ((TextView) card.findViewById(R.id.speciesName)).setText(species.nameRes);
            ((TextView) card.findViewById(R.id.speciesTrait)).setText(species.traitRes);
            card.setOnClickListener(v -> {
                Species.save(this, species);
                dialog.dismiss();
                showCreatePetDialog();
            });
            list.addView(card);
        }

        dialog.setOnDismissListener(d -> speciesDialogShowing = false);
        dialog.show();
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