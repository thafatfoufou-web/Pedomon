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
import com.example.pedomon.models.Species;
import com.example.pedomon.utils.Constants;
import com.example.pedomon.utils.DateUtils;
import com.example.pedomon.utils.EconomyRules;
import com.example.pedomon.utils.PetRules;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Classe centrale pour lire et modifier les données du jeu. Tout passe par un seul thread en
 * arrière-plan.
 */
public class PedomonRepository {

    private static final String TAG = "PedomonRepository";

    public static final String ERROR_INSUFFICIENT_COINS = "insufficient_coins";

    private static final int FLUSH_EVERY_STEPS = 10;
    private static final long FLUSH_EVERY_MS = 5000;

    private static volatile PedomonRepository instance;

    private final Context context;
    private final AppDatabase database;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Cache en mémoire : uniquement accédé depuis le thread "executor".
    private boolean cacheLoaded = false;
    private String cacheDate;
    private int cacheSteps;
    private int cacheCoins;
    private int cacheBalance;
    private int pendingSteps = 0;
    private long lastFlush = 0;

    /** Pour récupérer un résultat sur le thread principal. */
    public interface DataCallback<T> {
        void onResult(T result);
    }

    /** Constructeur privé, on passe par getInstance. */
    private PedomonRepository(Context context) {
        this.context = context;
        database = AppDatabase.getInstance(context);
    }

    /** Renvoie l'unique instance (singleton). */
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

    /**
     * Lance une tâche sur le thread de fond puis envoie le résultat au thread principal. Si ça
     * plante le résultat est null.
     */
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

    /** Lit le portefeuille, ou le crée s'il n'existe pas encore. */
    private WalletEntity loadWallet() {
        WalletEntity wallet = database.walletDao().getWallet();
        if (wallet == null) {
            wallet = new WalletEntity(1, 0, 0, DateUtils.todayKey());
            database.walletDao().save(wallet);
        }
        return wallet;
    }

    /**
     * Charge en mémoire les pas du jour. Si la date a changé, on sauvegarde d'abord l'ancien
     * jour.
     */
    private void loadCache(String today) {
        if (cacheLoaded && today.equals(cacheDate)) {
            return;
        }
        flushNow();
        StepHistoryEntity history = database.stepHistoryDao().getByDate(today);
        WalletEntity wallet = loadWallet();
        cacheDate = today;
        cacheSteps = history == null ? 0 : history.getSteps();
        cacheCoins = history == null ? 0 : history.getCoinsEarned();
        cacheBalance = wallet.getBalance();
        pendingSteps = 0;
        lastFlush = System.currentTimeMillis();
        cacheLoaded = true;
    }

    /** Écrit le cache dans la base. À appeler seulement depuis le thread de fond. */
    private void flushNow() {
        if (!cacheLoaded || pendingSteps == 0) {
            return;
        }
        database.runInTransaction(() -> {
            StepHistoryEntity history = database.stepHistoryDao().getByDate(cacheDate);
            if (history == null) {
                history = new StepHistoryEntity(cacheDate, cacheSteps, cacheCoins);
                history.setId((int) database.stepHistoryDao().insert(history));
            } else {
                history.setSteps(cacheSteps);
                history.setCoinsEarned(cacheCoins);
                database.stepHistoryDao().update(history);
            }
            WalletEntity wallet = loadWallet();
            wallet.setBalance(cacheBalance);
            database.walletDao().update(wallet);
        });
        pendingSteps = 0;
        lastFlush = System.currentTimeMillis();
    }

    /** Sauvegarde les pas en attente (appelé quand le suivi s'arrête). */
    public void flush() {
        executor.execute(() -> {
            try {
                flushNow();
            } catch (Exception e) {
                Log.e(TAG, "Erreur lors de la sauvegarde", e);
            }
        });
    }

    /** Donne les pas, le solde et les pièces du jour. */
    public void getTodaySummary(DataCallback<TodaySummary> callback) {
        runAsync(() -> {
            loadCache(DateUtils.todayKey());
            return new TodaySummary(cacheSteps, cacheBalance, cacheCoins);
        }, callback);
    }

    /**
     * Ajoute un pas et calcule les pièces gagnées. On sauvegarde tous les 10 pas ou toutes les
     * 5 secondes.
     */
    public void addStep(DataCallback<StepUpdate> callback) {
        runAsync(() -> {
            loadCache(DateUtils.todayKey());

            cacheSteps++;
            int newCoinTotal = EconomyRules.coinsForSteps(cacheSteps);
            int delta = EconomyRules.coinDelta(cacheCoins, cacheSteps);
            cacheCoins = newCoinTotal;
            cacheBalance += delta;
            pendingSteps++;

            long now = System.currentTimeMillis();
            if (pendingSteps >= FLUSH_EVERY_STEPS || now - lastFlush >= FLUSH_EVERY_MS) {
                flushNow();
            }
            return new StepUpdate(cacheSteps, cacheBalance, cacheCoins);
        }, callback);
    }

    /** Renvoie le compagnon avec ses jauges mises à jour selon le temps passé. */
    public void getPet(DataCallback<PetEntity> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            PetEntity pet = database.petDao().getPet();
            if (pet == null) {
                return null;
            }

            long now = System.currentTimeMillis();
            long elapsed = now - pet.getLastUpdate();
            if (elapsed >= 60000) {
                Species species = Species.current(context);
                float hunger = PetRules.decay(pet.getHunger(),
                        Constants.HUNGER_DECAY_PER_HOUR * species.hungerMult, elapsed);
                float happiness = PetRules.decay(pet.getHappiness(),
                        Constants.HAPPINESS_DECAY_PER_HOUR * species.happinessMult, elapsed);
                pet.setHunger(hunger);
                pet.setHappiness(happiness);
                pet.setLastUpdate(now);
                database.petDao().update(pet);
            }
            return pet;
        }), callback);
    }

    /** Crée le compagnon (80 de faim et de bonheur au départ). */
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

    /** Supprime le compagnon. Les pas et les PawCoins restent. */
    public void removePet(DataCallback<Boolean> callback) {
        runAsync(() -> {
            database.petDao().deletePet();
            return true;
        }, callback);
    }

    /** Caresse : met les jauges à jour puis ajoute du bonheur. */
    public void petPet(float happinessGain, DataCallback<PetEntity> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            PetEntity pet = database.petDao().getPet();
            if (pet == null) {
                return null;
            }
            long now = System.currentTimeMillis();
            long elapsed = now - pet.getLastUpdate();
            Species species = Species.current(context);
            pet.setHunger(PetRules.decay(pet.getHunger(),
                    Constants.HUNGER_DECAY_PER_HOUR * species.hungerMult, elapsed));
            float happiness = PetRules.decay(pet.getHappiness(),
                    Constants.HAPPINESS_DECAY_PER_HOUR * species.happinessMult, elapsed);
            pet.setHappiness(Math.min(100f, happiness + happinessGain));
            pet.setLastUpdate(now);
            database.petDao().update(pet);
            return pet;
        }), callback);
    }

    /**
     * Achète un article : vérifie le solde puis retire le prix. L'article est ajouté à
     * l'inventaire par l'appelant.
     */
    public void purchase(ShopItem item, DataCallback<PurchaseResult> callback) {
        runAsync(() -> {
            flushNow();
            cacheLoaded = false;

            return database.runInTransaction(() -> {
                WalletEntity wallet = loadWallet();
                if (wallet.getBalance() < item.getPrice()) {
                    return new PurchaseResult(false, ERROR_INSUFFICIENT_COINS,
                            wallet.getBalance());
                }
                wallet.setBalance(wallet.getBalance() - item.getPrice());
                database.walletDao().update(wallet);
                return new PurchaseResult(true, null, wallet.getBalance());
            });
        }, callback);
    }

    /** Donne un article au compagnon (effet doublé pour l'espèce favorite). */
    public void useItem(ShopItem item, DataCallback<PetEntity> callback) {
        runAsync(() -> database.runInTransaction(() -> {
            PetEntity pet = database.petDao().getPet();
            if (pet == null) {
                return null;
            }
            long now = System.currentTimeMillis();
            long elapsed = now - pet.getLastUpdate();
            Species species = Species.current(context);
            float mult = item.multiplierFor(species.id);
            int hungerGain = Math.round(item.getHungerGain() * mult);
            int happinessGain = Math.round(item.getHappinessGain() * mult);

            pet.setHunger(PetRules.decay(pet.getHunger(),
                    Constants.HUNGER_DECAY_PER_HOUR * species.hungerMult, elapsed));
            pet.setHappiness(PetRules.decay(pet.getHappiness(),
                    Constants.HAPPINESS_DECAY_PER_HOUR * species.happinessMult, elapsed));
            pet.setHunger(PetRules.addAndClamp(pet.getHunger(), hungerGain));
            pet.setHappiness(PetRules.addAndClamp(pet.getHappiness(), happinessGain));
            pet.setLastUpdate(now);
            database.petDao().update(pet);
            return pet;
        }), callback);
    }

    /** Renvoie l'historique, du jour le plus récent au plus ancien. */
    public void getHistory(DataCallback<List<StepHistoryEntity>> callback) {
        runAsync(() -> {
            flushNow();
            return database.stepHistoryDao().getAll();
        }, callback);
    }

    /** Pas, solde et pièces d'aujourd'hui. */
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

    /** Totaux après un nouveau pas. */
    public static class StepUpdate {
        public final int steps;
        public final int balance;
        public final int coinsEarned;

        public StepUpdate(int steps, int balance, int coinsEarned) {
            this.steps = steps;
            this.balance = balance;
            this.coinsEarned = coinsEarned;
        }
    }

    /** Résultat d'un achat. */
    public static class PurchaseResult {
        public final boolean success;
        public final String error;
        public final int newBalance;

        public PurchaseResult(boolean success, String error, int newBalance) {
            this.success = success;
            this.error = error;
            this.newBalance = newBalance;
        }
    }
}