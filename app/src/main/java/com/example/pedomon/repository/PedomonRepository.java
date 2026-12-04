package com.example.pedomon.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.pedomon.database.AppDatabase;
import com.example.pedomon.database.PetEntity;
import com.example.pedomon.database.StepHistoryEntity;
import com.example.pedomon.database.WalletEntity;
import com.example.pedomon.models.ShopItem;
import com.example.pedomon.utils.Constants;
import com.example.pedomon.utils.DateUtils;
import com.example.pedomon.utils.EconomyRules;
import com.example.pedomon.utils.PetRules;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Point central pour lire et modifier les données du jeu.
 * Toutes les opérations Room passent par un seul thread en arrière-plan.
 */
public class PedomonRepository {

    private static final String TAG = "PedomonRepository";

    public static final String ERROR_INSUFFICIENT_COINS = "insufficient_coins";
    public static final String ERROR_NO_PET = "no_pet";
    public static final String ERROR_UNKNOWN = "unknown";

    private static volatile PedomonRepository instance;

    private final AppDatabase database;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface DataCallback<T> {
        void onResult(T result);
    }

    private PedomonRepository(Context context) {
        database = AppDatabase.getInstance(context);
    }

    public static PedomonRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (PedomonRepository.class) {
                if (instance == null) {
                    instance = new PedomonRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private <T> void runAsync(Callable<T> task, DataCallback<T> callback) {
        executor.execute(() -> {
            T result = null;
            try {
                result = task.call();
            } catch (Exception e) {
                Log.e(TAG, "Erreur lors de l'accès aux données", e);
            }
            T finalResult = result;
            if (callback != null) {
                mainHandler.post(() -> callback.onResult(finalResult));
            }
        });
    }

    private WalletEntity loadWallet() {
        WalletEntity wallet = database.walletDao().getWallet();
        if (wallet == null) {
            wallet = new WalletEntity(1, 0, 0, DateUtils.todayKey());
            database.walletDao().save(wallet);
        }
        return wallet;
    }

    public void getTodaySummary(DataCallback<TodaySummary> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            String today = DateUtils.todayKey();
            StepHistoryEntity history = database.stepHistoryDao().getByDate(today);
            WalletEntity wallet = loadWallet();

            int steps = history == null ? 0 : history.getSteps();
            int earned = history == null ? 0 : history.getCoinsEarned();

            if (!today.equals(wallet.getDailyDate())) {
                wallet.setDailyDate(today);
                wallet.setDailyEarned(earned);
                database.walletDao().update(wallet);
            }

            return new TodaySummary(steps, wallet.getBalance(), earned);
        }), callback);
    }

    public void addStep(DataCallback<StepUpdate> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            String today = DateUtils.todayKey();

            StepHistoryEntity history = database.stepHistoryDao().getByDate(today);
            if (history == null) {
                history = new StepHistoryEntity(today, 0, 0);
                history.setId((int) database.stepHistoryDao().insert(history));
            }

            history.setSteps(history.getSteps() + 1);
            int newCoinTotal = EconomyRules.coinsForSteps(history.getSteps());
            int delta = EconomyRules.coinDelta(history.getCoinsEarned(), history.getSteps());
            history.setCoinsEarned(newCoinTotal);
            database.stepHistoryDao().update(history);

            WalletEntity wallet = loadWallet();
            if (!today.equals(wallet.getDailyDate())) {
                wallet.setDailyDate(today);
                wallet.setDailyEarned(0);
            }
            wallet.setDailyEarned(history.getCoinsEarned());
            wallet.setBalance(wallet.getBalance() + delta);
            database.walletDao().update(wallet);

            return new StepUpdate(history.getSteps(), wallet.getBalance(),
                    history.getCoinsEarned(), delta);
        }), callback);
    }

    public void getPet(DataCallback<PetEntity> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            PetEntity pet = database.petDao().getPet();
            if (pet == null) {
                return null;
            }

            long now = System.currentTimeMillis();
            long elapsed = now - pet.getLastUpdate();
            if (elapsed >= 60000) {
                float hunger = PetRules.decay(pet.getHunger(),
                        Constants.HUNGER_DECAY_PER_HOUR, elapsed);
                float happiness = PetRules.decay(pet.getHappiness(),
                        Constants.HAPPINESS_DECAY_PER_HOUR, elapsed);
                pet.setHunger(hunger);
                pet.setHappiness(happiness);
                pet.setLastUpdate(now);
                database.petDao().update(pet);
            }
            return pet;
        }), callback);
    }

    public void createPet(String name, DataCallback<PetEntity> callback) {
        runAsync(() -> {
            String finalName = name == null ? "" : name.trim();
            if (finalName.isEmpty()) {
                finalName = "Compagnon";
            }
            PetEntity existing = database.petDao().getPet();
            if (existing != null) {
                return existing;
            }
            PetEntity pet = new PetEntity(1, finalName, 80f, 80f, System.currentTimeMillis());
            database.petDao().save(pet);
            return pet;
        }, callback);
    }

    public void removePet(DataCallback<Boolean> callback) {
        runAsync(() -> {
            database.petDao().deletePet();
            return true;
        }, callback);
    }

    public void purchase(ShopItem item, DataCallback<PurchaseResult> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            WalletEntity wallet = loadWallet();
            PetEntity pet = database.petDao().getPet();

            if (pet == null) {
                return new PurchaseResult(false, ERROR_NO_PET, wallet.getBalance(), null);
            }
            if (wallet.getBalance() < item.getPrice()) {
                return new PurchaseResult(false, ERROR_INSUFFICIENT_COINS,
                        wallet.getBalance(), pet);
            }

            wallet.setBalance(wallet.getBalance() - item.getPrice());
            database.walletDao().update(wallet);

            long now = System.currentTimeMillis();
            long elapsed = now - pet.getLastUpdate();
            pet.setHunger(PetRules.decay(pet.getHunger(),
                    Constants.HUNGER_DECAY_PER_HOUR, elapsed));
            pet.setHappiness(PetRules.decay(pet.getHappiness(),
                    Constants.HAPPINESS_DECAY_PER_HOUR, elapsed));
            pet.setHunger(PetRules.addAndClamp(pet.getHunger(), item.getHungerGain()));
            pet.setHappiness(PetRules.addAndClamp(pet.getHappiness(), item.getHappinessGain()));
            pet.setLastUpdate(now);
            database.petDao().update(pet);

            return new PurchaseResult(true, null, wallet.getBalance(), pet);
        }), callback);
    }

    public void getHistory(DataCallback<List<StepHistoryEntity>> callback) {
        runAsync(() -> database.stepHistoryDao().getAll(), callback);
    }

    public static class TodaySummary {
        public final int steps;
        public final int balance;
        public final int coinsEarned;

        public TodaySummary(int steps, int balance, int coinsEarned) {
            this.steps = steps;
            this.balance = balance;
            this.coinsEarned = coinsEarned;
        }
    }

    public static class StepUpdate {
        public final int steps;
        public final int balance;
        public final int coinsEarned;
        public final int coinsAdded;

        public StepUpdate(int steps, int balance, int coinsEarned, int coinsAdded) {
            this.steps = steps;
            this.balance = balance;
            this.coinsEarned = coinsEarned;
            this.coinsAdded = coinsAdded;
        }
    }

    public static class PurchaseResult {
        public final boolean success;
        public final String error;
        public final int newBalance;
        public final PetEntity pet;

        public PurchaseResult(boolean success, String error, int newBalance, PetEntity pet) {
            this.success = success;
            this.error = error;
            this.newBalance = newBalance;
            this.pet = pet;
        }
    }
}
