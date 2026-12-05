# Pedomon

A step-counting virtual pet game for Android, written in Java. You walk, your phone's accelerometer detects your steps, the steps earn **PawCoins**, and you spend the coins to feed and entertain your companion.

---

## Table of contents

1. [Group members](#1-group-members)
2. [Description of the app](#2-description-of-the-app)
3. [Course requirements](#3-course-requirements)
4. [Architecture](#4-architecture)
5. [Project structure](#5-project-structure)
6. [Activities](#6-activities)
7. [Activity and service life-cycle](#7-activity-and-service-life-cycle)
8. [Intents and broadcasts](#8-intents-and-broadcasts)
9. [Background services and threads](#9-background-services-and-threads)
10. [Sensor and step detection](#10-sensor-and-step-detection)
11. [Game rules](#11-game-rules)
12. [Data persistence](#12-data-persistence)
13. [Permissions](#13-permissions)
14. [Notifications](#14-notifications)
15. [Battery management](#15-battery-management)
16. [User interface and localization](#16-user-interface-and-localization)
17. [Error handling](#17-error-handling)
18. [Build and run](#18-build-and-run)
19. [Manual test plan](#19-manual-test-plan)
20. [Known limitations and future work](#20-known-limitations-and-future-work)
21. [Libraries, code reuse and references](#21-libraries-code-reuse-and-references)

---

## 1. Group members

| Name | E-mail |
|---|---|
| thafat Boukirat | thafat.boukirat@cyu.etu.fr |
| Raharimanana Tianantene | placeholder |

**Repository:** https://github.com/thafatfoufou-web/Pedomon

---

## 2. Description of the app

Pedomon encourages physical activity by linking walking to the care of a virtual pet.

### Game loop

1. On first launch, the player chooses a species and names the companion.
2. The player starts step tracking.
3. Detected steps earn PawCoins, up to a daily limit.
4. The player buys food and toys in the shop. Purchases go into an inventory.
5. The player gives items to the companion to raise its hunger and happiness gauges.
6. Both gauges decrease over time, even when the app is closed. A notification warns the player when the companion is hungry or sad.

### Main features

- Five companions (bear, cat, rabbit, dog, fox) with different needs
- Step detection from raw accelerometer data
- Tracking that continues in the background and with the screen off
- Shop, inventory and favorite items with a doubled effect
- Petting the companion by tapping it, with a bounce, a heart animation and haptic feedback
- Daily step history
- Adjustable detection sensitivity and minimum step interval
- French and English interface
- Battery-aware tracking

---

## 3. Project requirements

| Requirement | How Pedomon meets it |
|---|---|
| At least 3 activities | 5 activities: `MainActivity`, `ShopActivity`, `HistoryActivity`, `SettingsActivity`, `HowItWorksActivity` |
| Manages the activity life-cycle | Receiver registered in `onStart` and unregistered in `onStop`, UI refreshed in `onResume`, data persisted outside the activities |
| At least 1 background service | `StepTrackingService`, plus the periodic `PetAlertWorker` |
| At least 1 sensor | Accelerometer (`Sensor.TYPE_ACCELEROMETER`) |

---

## 4. Architecture

The code is organized in layers, each with its own package.

```
 Activities + Adapters (UI)
        |            ^
        | calls      | callbacks on the main thread
        v            |
       PedomonRepository 
        |
        v
 Room database (pets, wallet, step_history)

 Accelerometer -> StepDetector -> StepTrackingService -> PedomonRepository
                                          |
                                          +-- broadcasts --> MainActivity
                                          +-- ongoing notification

 WorkManager -> PetAlertWorker -> Room database -> notification
```

### Design choices

- **Repository pattern.** The activities and the tracking service read and change game data through `PedomonRepository`. `PetAlertWorker` being exception: it reads the pet directly through the DAO, on its own background thread.
- **Singletons.** `PedomonRepository` and `AppDatabase` each have one instance, created with double-checked locking and the application context, which avoids leaking an activity.
- **Rules kept apart from the UI.** Game logic lives in utility classes such as `PetRules`, `EconomyRules` and `Petting`.
- **Local only.** All game data is stored on the device.

---

## 5. Project structure

```
app/src/main/
├── AndroidManifest.xml
├── java/com/example/pedomon/
│   ├── PedomonApplication.java      App start-up: language and periodic alerts
│   ├── activities/
│   │   ├── MainActivity.java        Home screen
│   │   ├── ShopActivity.java        Buying items
│   │   ├── HistoryActivity.java     Daily step history
│   │   ├── SettingsActivity.java    Sensitivity, interval, language
│   │   └── HowItWorksActivity.java  Explanation screen
│   ├── adapters/
│   │   ├── ShopAdapter.java         RecyclerView adapter for the shop
│   │   └── HistoryAdapter.java      RecyclerView adapter for the history
│   ├── database/
│   │   ├── AppDatabase.java         Room database
│   │   ├── PetDao.java / PetEntity.java
│   │   ├── WalletDao.java / WalletEntity.java
│   │   └── StepHistoryDao.java / StepHistoryEntity.java
│   ├── models/
│   │   ├── Species.java             Companion types and special items
│   │   └── ShopItem.java            Item price and effects
│   ├── repository/
│   │   └── PedomonRepository.java   Data access and background thread
│   ├── sensors/
│   │   └── StepDetector.java        Step detection algorithm
│   ├── services/
│   │   ├── StepTrackingService.java Foreground service
│   │   └── PetAlertWorker.java      Periodic companion check
│   └── utils/
│       ├── BatteryHelper.java       Battery modes
│       ├── Constants.java           Shared constants and general shop items
│       ├── DateUtils.java           Date keys and formatting
│       ├── EconomyRules.java        Steps to coins conversion
│       ├── Inventory.java           Owned items
│       ├── PetRules.java            Gauge decay and companion state
│       └── Petting.java             Petting charges
└── res/
    ├── drawable/    Vector icons, backgrounds and companion images
    ├── layout/      Activity, dialog and list item layouts
    ├── values/      colors.xml, themes.xml, strings.xml (French)
    └── values-en/   strings.xml (English)
```

### Layouts

| File | Used for |
|---|---|
| `activity_main.xml` | Home screen |
| `activity_shop.xml` | Shop |
| `activity_history.xml` | History |
| `activity_settings.xml` | Settings |
| `activity_how_it_works.xml` | Explanation screen |
| `dialog_pick_species.xml` | Species selection |
| `dialog_pet_name.xml` | Naming the companion |
| `dialog_inventory.xml` | Inventory |
| `item_species.xml` | One species card |
| `item_inventory.xml` | One inventory row |
| `item_shop.xml` | One shop item |
| `item_history.xml` | One day of history |

---

## 6. Activities

### 6.1 MainActivity (launcher)

The home screen. It shows:

- today's steps, the coin balance and a progress bar toward the daily coin limit;
- the companion's image, name, state, message, species trait, hunger and happiness;
- buttons to start or stop tracking, open the inventory, shop, history, settings and explanation screen, and remove the companion.

It also:

- checks that an accelerometer exists, and disables tracking otherwise;
- requests the runtime permissions;
- receives live updates from the tracking service through a `BroadcastReceiver`;
- shows the species, naming, inventory, removal and missing-sensor dialogs;
- uses flags such as `speciesDialogShowing` and `petDialogShowing` to avoid opening duplicate dialogs.

If an item cannot be applied to the companion, it is returned to the inventory.

### 6.2 ShopActivity

Lists items in a `RecyclerView`: the current species' special item first, then the other special items, then the general items. Each card shows the description, effects for the current companion, favorite species and price. Buy buttons are disabled while a purchase is in progress, which prevents double purchases. The screen reports success, insufficient coins, missing companion or failure.

### 6.3 HistoryActivity

Shows one card per recorded day (date, steps, coins earned), newest first. Pending steps are saved before the history is read. A message is shown when the history is empty.

### 6.4 SettingsActivity

| Setting | Control | Applied |
|---|---|---|
| Detection sensitivity (0.5 to 3.0 m/s², step 0.1) | SeekBar | On **Save**, used at the next tracking start |
| Minimum interval between steps (330 to 600 ms, step 10 ms) | SeekBar | On **Save**, used at the next tracking start |
| Language (French or English) | Toggle group | Immediately |

### 6.5 HowItWorksActivity

A static guide explaining the conversion rate, the daily limit, the three stages of the game and a tip. Numbers are taken from `Constants`, so the text follows the real rules.

---

## 7. Activity and service life-cycle

### MainActivity

| Callback | Work done |
|---|---|
| `onCreate` | Inflates the layout, binds views, sets listeners, checks the sensor |
| `onStart` | Registers the step receiver (`RECEIVER_NOT_EXPORTED`) |
| `onResume` | Cancels the companion alert, refreshes texts and data, synchronizes the tracking button with the real service state |
| `onStop` | Unregisters the receiver, so a hidden screen receives no updates |
| `onConfigurationChanged` | Reloads texts and data after a language or layout direction change |

### Going to the background

When the app loses the screen, the activity stops listening, but `StepTrackingService` keeps counting. When the user returns, `onResume` reads the current totals from the repository, so steps taken in the meantime appear.

### Other activities

- `ShopActivity` refreshes the balance and texts in `onResume`.
- `HistoryActivity` loads its data in `onCreate`.
- All five activities declare `android:configChanges="locale|layoutDirection"` and handle these changes without being recreated. Other changes, such as rotation, follow the default Android behavior (the activity is recreated).

### StepTrackingService

| Callback | Work done |
|---|---|
| `onCreate` | Gets the repository, preferences and sensor, creates the notification channel |
| `onStartCommand` | Handles the start and stop actions; returns `START_STICKY` when tracking |
| `onDestroy` | Unregisters the sensor and battery receiver, saves pending steps, updates the state |

`stopWithTask="false"` means that removing the app from the recent apps list does not by itself stop the service. Some manufacturers may still end it.

---

## 8. Intents and broadcasts

### Explicit intents between activities

| From | To | Trigger |
|---|---|---|
| `MainActivity` | `ShopActivity` | Shop button |
| `MainActivity` | `HistoryActivity` | History button |
| `MainActivity` | `SettingsActivity` | Settings button |
| `MainActivity` | `HowItWorksActivity` | "How it works" button |

Secondary screens return with `finish()` from the toolbar's back arrow.

### Launcher intent filter

`MainActivity` is the only exported activity, with `android.intent.action.MAIN` and `android.intent.category.LAUNCHER`.

### Service intents

| Action | Sent by | Effect |
|---|---|---|
| `com.example.pedomon.START_TRACKING` | `MainActivity` (`startForegroundService`) | Starts tracking |
| `com.example.pedomon.STOP_TRACKING` | `MainActivity` or the notification's Stop button | Stops tracking |

### Pending intents

| Created by | Target | Purpose |
|---|---|---|
| `StepTrackingService` | `MainActivity` | Open the app from the tracking notification |
| `StepTrackingService` | `StepTrackingService` | Stop button |
| `StepTrackingService` | `MainActivity` | Open the app from the "tracking paused" notification |
| `PetAlertWorker` | `MainActivity` | Open the app from a companion alert |

All use `FLAG_IMMUTABLE`.

### Application broadcasts (service to MainActivity)

| Constant | Extras | Meaning |
|---|---|---|
| `ACTION_STEP_UPDATE` | steps, balance, coins earned today | A step was counted |
| `ACTION_TRACKING_STATE` | running (boolean) | Tracking started or stopped |
| `ACTION_TRACKING_ERROR` | error message | Tracking failed |
| `ACTION_SENSOR_MISSING` | none | No accelerometer |

These broadcasts are restricted to the app with `setPackage(getPackageName())`.

### System broadcast

`Intent.ACTION_BATTERY_CHANGED` is read once with `BatteryHelper.mode()` and observed continuously by the service while tracking.

---

## 9. Background services and threads

### 9.1 StepTrackingService (foreground service)

- Type `health` (passed explicitly on Android 14 and later).
- Keeps the accelerometer listener active while the app is in the background.
- Shows an ongoing notification with today's steps, the balance and a Stop button.
- Updates that notification on a step at most every 5 s (30 s in eco mode).
- Sends each counted step to the repository, then broadcasts the new totals.
- It is a started service; `onBind` returns `null`.

### 9.2 PetAlertWorker (WorkManager)

- Scheduled in `PedomonApplication` as unique periodic work (`pet_alerts`) every 15 minutes. Android may delay the execution.
- Runs only when the battery is not low.
- Computes the companion's current gauges without writing them to the database.
- Sends a notification if the companion is hungry or sad.
- Waits 6 hours before repeating an alert for the same state. A happy state resets this memory.

### 9.3 Repository thread

Room operations are kept off the main thread:

- `PedomonRepository` uses a single-thread `ExecutorService`, so its operations run one at a time, in order.
- Results return to the UI through a `Handler` on the main `Looper`, using the `DataCallback<T>` interface.
- Multi-step changes (purchase, item use, petting, saving steps) run in Room transactions.

### 9.4 Step cache

To avoid writing to the database at every step, the repository keeps today's totals in memory. When a step arrives, the cache is saved if 10 steps are pending or 5 seconds have passed since the last save. It is also saved when tracking stops, before a purchase, before reading the history and when the date changes. The date change is detected at the next step or summary request.

---

## 10. Sensor and step detection

**Sensor:** accelerometer. It is declared with `required="false"`, so the app can be installed on a device without one; tracking is then unavailable.

**Sampling:** `SENSOR_DELAY_UI` in normal mode, 100 000 µs (about 10 Hz) in eco mode. Android treats these rates as hints.

### Algorithm (`StepDetector`)

1. Compute the magnitude `sqrt(x² + y² + z²)`, which reduces the dependence on phone orientation.
2. Ignore violent shocks above 35 m/s² (for example a dropped phone).
3. Estimate gravity with a low-pass filter: `gravity = 0.8 × gravity + 0.2 × magnitude`.
4. Subtract it: `linear = magnitude − gravity`.
5. A peak starts when `linear` exceeds the threshold.
6. The detector can accept a new peak only after `linear` falls below 40% of the threshold (hysteresis).
7. Peaks during the first 500 ms are ignored (warm-up).
8. The first peak is only a time reference.
9. A later peak counts as a step only if the time since the previous peak is within the walking cadence: at least the larger of the user's minimum interval and `MIN_CADENCE_INTERVAL_MS`, and at most `MAX_CADENCE_INTERVAL_MS`.

| Parameter | Value |
|---|---|
| Default threshold | 1.2 m/s² |
| Default minimum interval | 340 ms |
| Minimum cadence interval | 330 ms (about 3 steps per second) |
| Maximum cadence interval | 1000 ms (1 step per second) |

---

## 11. Game rules

### 11.1 PawCoins

- 10 steps = 1 PawCoin.
- Daily limit: 300 PawCoins, reached at 3 000 steps.
- Steps keep being counted after the limit is reached, but no further coins are given.
- `EconomyRules.coinsForSteps` computes `min(300, steps / 10)`. `coinDelta` returns only the coins not yet credited and is never negative.

### 11.2 Companions

A new companion starts with hunger 80 and happiness 80. A higher gauge is better: feeding raises the "hunger" gauge. Each species multiplies the base decay rates.

| Species | Hunger decay | Happiness decay | Character |
|---|---|---|---|
| Bear | ×1.5 | ×1.0 | Big appetite |
| Cat | ×1.2 | ×0.6 | Independent |
| Rabbit | ×0.9 | ×1.6 | Cuddly |
| Dog | ×1.3 | ×0.8 | Loyal |
| Fox | ×0.7 | ×1.3 | Free spirit |

- Base hunger decay: 4 points per hour.
- Base happiness decay: 2 points per hour.
- Both gauges stay between 0 and 100.

| State | Condition (`PetRules.getState`) |
|---|---|
| Hungry | Hunger below 40 |
| Sad | Happiness below 40 |
| Hungry or sad | If both are below 40, the lower gauge decides (hungry if equal) |
| Happy | Both at 40 or more |


Decay is computed from the time elapsed since `lastUpdate`, so no process has to run continuously. When the pet is simply displayed, the new values are saved only if at least one minute has passed.

### 11.3 Special items

| Item | Favorite of | Price | Hunger | Happiness |
|---|---|---|---|---|
| Honey pot | Bear | 30 | +25 | +5 |
| Yarn ball | Cat | 25 | 0 | +20 |
| Carrot | Rabbit | 25 | +15 | +12 |
| Chewy bone | Dog | 30 | +13 | +18 |
| Wild berries | Fox | 30 | +13 | +15 |

The values above are the base effects. They are **doubled** when the item is given to its favorite species.

### 11.4 General items

| Item | Price | Hunger | Happiness |
|---|---|---|---|
| Biscuit | 10 | +8 | 0 |
| Kibble | 25 | +20 | 0 |
| Steak | 60 | +50 | 0 |
| Ball | 30 | 0 | +20 |
| Teddy bear | 50 | 0 | +35 |

### 11.5 Petting

- Tapping the companion gives +1.5 happiness and uses one charge.
- Up to 10 charges; one is recovered every 15 seconds.
- With no charge left, the companion still bounces and a message says it needs a break.

### 11.6 Removing a companion

After confirmation, the companion is deleted. Steps and PawCoins are kept, and the player can choose a new one.

---

## 12. Data persistence

### Room database (`pedomon.db`, version 1)

**`pets`**

| Column | Type | Description |
|---|---|---|
| id (primary key) | int | Always 1: one companion at a time |
| name | String | Companion name |
| hunger | float | Hunger gauge |
| happiness | float | Happiness gauge |
| lastUpdate | long | Time of last computation (ms) |

**`wallet`**

| Column | Type | Description |
|---|---|---|
| id (primary key) | int | Always 1 |
| balance | int | PawCoins available |
| dailyEarned | int | Reserved; daily earnings are read from `step_history` |
| dailyDate | String | Date set when the wallet is created |

**`step_history`**

| Column | Type | Description |
|---|---|---|
| id (primary key, auto) | int | Row identifier |
| date (unique) | String | Day |
| steps | int | Steps that day |
| coinsEarned | int | Coins earned that day |

### SharedPreferences

Used for small values: selected species, language, detection threshold, minimum interval, tracking state, petting charges, last companion alert and whether the notification permission was already requested.

**Inventory.** The `Inventory` class stores the number of copies of each item in the `pedomon_prefs` file, under the key `inv_<item id>` (for example `inv_biscuit`). Its catalog gathers the special items of all species and the general items, so every owned item can be listed.

---

## 13. Permissions

| Permission | Reason | Runtime request |
|---|---|---|
| `FOREGROUND_SERVICE` | Run the tracking service | No |
| `FOREGROUND_SERVICE_HEALTH` | Health type of the service | No |
| `ACTIVITY_RECOGNITION` | Physical activity tracking | Android 10+ |
| `POST_NOTIFICATIONS` | Tracking and companion notifications | Android 13+ |

The app uses the Activity Result API. If a required permission is refused, tracking does not start and a message explains why. The notification permission is also requested once when a companion is first displayed.

---

## 14. Notifications

| Notification | ID | Channel | Importance |
|---|---|---|---|
| Ongoing tracking | 1001 | `pedomon_steps` | Low |
| Tracking paused (battery) | 1002 | `pedomon_steps` | Low |
| Companion hungry or sad | 2001 | `pedomon_pet` | Default |

---

## 15. Battery management

| Mode | Condition (not plugged in) | Behavior |
|---|---|---|
| Normal | Above 20%, or charging | `SENSOR_DELAY_UI`, notification refresh every 5 s |
| Low (eco) | 20% or less | About 10 Hz sampling, refresh every 30 s, "Eco mode" label |
| Critical | 5% or less | Tracking stops and a notification explains why |

The mode adapts while tracking is running. Changing between normal and eco registers the sensor again with the new rate. Tracking does not restart automatically after a critical stop.

---

## 16. User interface and localization

- Material 3 light theme without the default action bar (`Theme.Pedomon`).
- Warm palette: brown primary, orange secondary, cream background.
- Cards, rounded buttons, progress bars and `RecyclerView` lists.
- Vector drawables, with happy, hungry and sad images for each species.
- French is the default language (`values/`); English is in `values-en/`.
- The language is applied with `AppCompatDelegate.setApplicationLocales`.

---

## 17. Error handling

- Missing accelerometer: dialog, and tracking disabled.
- Sensor registration failure or foreground service failure: error message, and the service stops.
- Database exceptions in repository requests: logged, and the callback receives `null`.
- Empty companion name: error shown in the input field.
- Not enough coins, or no companion: explicit message in the shop.
- Callbacks that update dialogs or the companion check in several places that the activity is still alive.

---

## 18. Build and run

**Requirements:** Android Studio and a physical Android phone (recommended, since walking is hard to simulate on an emulator).

- Minimum SDK: 26 (Android 8.0)
- Target and compile SDK: 35
- Java 17

**Steps:**

1. get the repository from: `https://github.com/thafatfoufou-web/Pedomon.git`
2. Open the project folder in Android Studio.
3. Wait for the Gradle synchronization.
4. Connect a phone with USB debugging enabled.
5. Run the project
6. Choose a companion, press **Start tracking** and grant the permissions.

---

## 19. Manual test plan

| # | Test | Expected result |
|---|---|---|
| 1 | First launch | Species choice, then naming dialog |
| 2 | Start tracking and walk | Steps increase |
| 3 | Send the app to the background and walk | Notification and totals keep updating |
| 4 | Turn the screen off and walk | Steps are added |
| 5 | Press Stop in the notification | Tracking stops |
| 6 | Refuse a permission | Explanation message, tracking stays off |
| 7 | Buy with too few coins | "Not enough PawCoins" |
| 8 | Buy an item and give it | Inventory decreases, gauges increase |
| 9 | Give a favorite item | Effect is doubled |
| 10 | Tap the companion repeatedly | Charges run out, "needs a break" message |
| 11 | Change the language | Texts switch between French and English |
| 12 | Simulate low battery | Eco mode, then pause at critical level |


---

## 20. Known limitations and future work

**Limitations**

- Accelerometer-based detection is approximate; shaking the phone rhythmically can count as steps.
- The first step of each walking sequence is not counted.
- If the process is killed, steps not yet saved can be lost.
- Tracking is not restarted automatically after the phone reboots.
- On Android 13+, refusing notifications also prevents tracking from starting.
- Only one companion at a time.

**Possible improvements**

- use step counter sensor and accelerometer as a backup
- add quests and wardrobe
- add pet animations 
- Add dark mode

---

## 21. Libraries, code reuse and references

### Libraries

| Library | Version |
|---|---|
| `androidx.appcompat:appcompat` | 1.7.0 |
| `androidx.core:core` | 1.13.1 |
| `androidx.recyclerview:recyclerview` | 1.3.2 |
| `androidx.constraintlayout:constraintlayout` | 2.1.4 |
| `com.google.android.material:material` | 1.12.0 |
| `androidx.work:work-runtime` | 2.9.1 |
| `androidx.room:room-runtime` and `room-compiler` | 2.6.1 |
| `junit:junit` (tests) | 4.13.2 |


### Documentation

- Android sensors: https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview
- Activity life-cycle: https://developer.android.com/guide/components/activities/activity-lifecycle
- Foreground services: https://developer.android.com/develop/background-work/services/fgs
- Room: https://developer.android.com/training/data-storage/room
- WorkManager: https://developer.android.com/topic/libraries/architecture/workmanager
