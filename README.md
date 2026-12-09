# Pedomon

Pedomon is a step counting virtual pet game for Android, written in Java. The player walks, the accelerometer of the phone detects the steps, the steps give PawCoins, and the coins are used to feed the companion and to buy it toys.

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
16. [Audio and animation](#16-audio-and-animation)
17. [User interface and localization](#17-user-interface-and-localization)
18. [Error handling](#18-error-handling)
19. [Build and run](#19-build-and-run)
20. [Manual test plan](#20-manual-test-plan)
21. [Known limitations and future work](#21-known-limitations-and-future-work)
22. [Libraries, code reuse and references](#22-libraries-code-reuse-and-references)

---

## 1. Group members

| Name | E-mail |
|---|---|
| thafat Boukirat | thafat.boukirat@cyu.etu.fr |
| Raharimanana Tianantene | tianantenaina.raharimanana@etu.cyu.fr |

**Repository:** https://github.com/thafatfoufou-web/Pedomon

---

## 2. Description of the app

The idea of Pedomon is to make people walk more by linking the steps to the care of a virtual pet.

### How the game works

1. The first time the app is opened, the player chooses a species and gives a name to the companion.
2. The player starts the step tracking.
3. The steps give PawCoins, with a limit per day.
4. In the shop the player buys food and toys. They go in the inventory.
5. The player gives the items to the companion. This raises its hunger and happiness gauges.
6. Both gauges go down with time, even if the app is closed. If the companion is hungry or sad, a notification is sent.
7. The player can also tap the companion to pet it and hear it react.

### Main features

- Five companions (bear, cat, rabbit, dog, fox), each one with different needs
- Step detection from the raw accelerometer data
- The tracking goes on in the background and when the screen is off
- Shop, inventory, and favorite items that have a doubled effect
- Petting by tapping: the companion bounces, a heart appears, and we hear an animal sound with a small vibration
- Idle animation: the companion bobs a little, and at night it sleeps with "Zzz" and a snoring sound
- Background music and sound effects (animal sounds and snoring), both can be turned off
- History of the steps per day
- Detection sensitivity and minimum interval between steps can be changed
- French and English
- The tracking and the audio adapt to the battery level

---

## 3. Course requirements

### Project requirements

| Requirement | What we did |
|---|---|
| At least 3 activities | 5 activities: `MainActivity`, `ShopActivity`, `HistoryActivity`, `SettingsActivity`, `HowItWorksActivity` |
| Manage the activity life-cycle | The receiver is registered in `onStart` and unregistered in `onStop`. The screen is refreshed in `onResume`. Audio and animations are released in `onStop`. The data is saved outside of the activities. |
| At least 1 background service | `StepTrackingService`, and also the periodic `PetAlertWorker` |
| At least 1 sensor | Accelerometer (`Sensor.TYPE_ACCELEROMETER`) |

### Where we used the lectures

| Lecture | In Pedomon |
|---|---|
| Sensors (Lec 5) | `SensorManager`, `SensorEventListener`, the accelerometer, the sampling rate, and the sensor is unregistered when we don't need it |
| Services and broadcast receivers (Lec 4) | Foreground `StepTrackingService`, `BroadcastReceiver` for the broadcasts of the app and for the system `ACTION_BATTERY_CHANGED` |
| Data storage (Lec 3) | `SharedPreferences` for the settings and the inventory, SQLite with Room for the pet, the wallet and the history |
| Audio (Lec 7) | `SoundPool` for the short animal sounds and the snore, `MediaPlayer` for the music loop |
| Haptic feedback | `performHapticFeedback` when the companion is tapped |

---

## 4. Architecture

The code is split in layers and each layer has its own package.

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
                                          +-- battery receiver (eco mode)

 WorkManager -> PetAlertWorker -> Room database -> notification

 MainActivity -> SoundEffects (SoundPool) and MusicPlayer (MediaPlayer)
```

### Choices we made

- **Repository.** The activities and the tracking service use `PedomonRepository` to read and change the game data. Only `PetAlertWorker` does not: it reads the pet directly with the DAO, because it already runs on its own background thread.
- **Singletons.** `PedomonRepository` and `AppDatabase` have only one instance each. We create it with a double-checked locking and the application context, so an activity is never kept in memory by mistake.
- **Rules outside of the UI.** The game logic is in small classes like `PetRules`, `EconomyRules` and `Petting`, not in the activities.
- **Free the resources.** Audio and animations are stopped in `onStop`, so nothing runs when the screen is not visible.
- **Local only.** Everything is stored on the phone.

---

## 5. Project structure

```
app/src/main/
├── AndroidManifest.xml
├── java/com/example/pedomon/
│   ├── PedomonApplication.java      App start: language and periodic alerts
│   ├── activities/
│   │   ├── MainActivity.java        Home screen
│   │   ├── ShopActivity.java        Buying items
│   │   ├── HistoryActivity.java     Steps history
│   │   ├── SettingsActivity.java    Sensitivity, interval, language, audio
│   │   └── HowItWorksActivity.java  Explanation screen
│   ├── adapters/
│   │   ├── ShopAdapter.java         RecyclerView adapter of the shop
│   │   └── HistoryAdapter.java      RecyclerView adapter of the history
│   ├── database/
│   │   ├── AppDatabase.java         Room database
│   │   ├── PetDao.java / PetEntity.java
│   │   ├── WalletDao.java / WalletEntity.java
│   │   └── StepHistoryDao.java / StepHistoryEntity.java
│   ├── models/
│   │   ├── Species.java             The companions and their special items
│   │   └── ShopItem.java            Item id, price, effects and favorite species
│   ├── repository/
│   │   └── PedomonRepository.java   Data access and background thread
│   ├── sensors/
│   │   └── StepDetector.java        Step detection algorithm
│   ├── services/
│   │   ├── StepTrackingService.java Foreground service
│   │   └── PetAlertWorker.java      Periodic check of the companion
│   └── utils/
│       ├── AudioSettings.java       Sound and music switches
│       ├── BatteryHelper.java       Battery modes
│       ├── Constants.java           Constants and general shop items
│       ├── DateUtils.java           Date keys and display
│       ├── EconomyRules.java        Steps to coins
│       ├── Inventory.java           Items owned by the player
│       ├── MusicPlayer.java         Background music (MediaPlayer)
│       ├── PetRules.java            Gauge decay and state of the companion
│       ├── Petting.java             Petting charges
│       └── SoundEffects.java        Animal sounds and snore (SoundPool)
└── res/
    ├── drawable/    Vector icons, item icons and companion images
    ├── layout/      Layouts of the activities, dialogs and list items
    ├── raw/         Animal sounds, snore and music loop (WAV)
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
| `dialog_pick_species.xml` | Choosing the species |
| `dialog_pet_name.xml` | Naming the companion |
| `dialog_inventory.xml` | Inventory |
| `item_species.xml` | One species card |
| `item_inventory.xml` | One row of the inventory |
| `item_shop.xml` | One item of the shop |
| `item_history.xml` | One day of the history |

### Drawables

All the images are vector drawables that we wrote in XML.

| Files | Content |
|---|---|
| `pet_*_happy / hungry / sad.xml` | 3 moods for each of the 5 species. The bear files have no species in the name: `pet_happy`, `pet_hungry`, `pet_sad` |
| `ic_item_*.xml` | One icon for each shop item (10 icons) |
| `ic_heart.xml` | The heart shown when we pet the companion |
| `ic_how_walk / coin / care.xml` | Icons of the explanation screen |
| `ic_launcher`, `ic_paw`, `ic_back`, `ic_help_outline`, `bg_how_*` | Launcher icon and other parts of the interface |

### Audio files (`res/raw`)

| File | Use |
|---|---|
| `snd_bear.wav`, `snd_cat.wav`, `snd_rabbit.wav`, `snd_dog.wav`, `snd_fox.wav` | One short sound for each species, played when we pet it  |
| `snd_snore.wav` | Snore of the sleeping companion, repeated while it sleeps  |
| `music_loop.wav` | Background music loop, about 25 s (1 MB) |

---

## 6. Activities

### 6.1 MainActivity (launcher)

This is the home screen. It shows:

- the steps of the day, the coins and a progress bar for the daily coin limit;
- the image of the companion, its name, its state, a message, the trait of the species, and the hunger and happiness gauges;
- buttons to start or stop the tracking, open the inventory, the shop, the history, the settings, the explanation screen, and to remove the companion.

It also:

- checks if the phone has an accelerometer, and disables the tracking if not;
- asks for the runtime permissions;
- gets the live updates of the tracking service with a `BroadcastReceiver`;
- plays the idle animation of the companion, its sound when we pet it, and the snore when it sleeps;
- starts the background music while the screen is visible;
- shows the dialogs (species, name, inventory, remove, no sensor);
- uses booleans like `speciesDialogShowing` and `petDialogShowing` so the same dialog is not opened twice.

If an item cannot be given to the companion, it goes back in the inventory.

### 6.2 ShopActivity

The items are in a `RecyclerView`. First comes the special item of the current species, then the special items of the other species, then the general items. Each card shows the icon, the description, the effects for the current companion (already doubled if it is a favorite), the favorite species and the price. When we buy an item, the coins are spent and the item goes in the inventory. The companion is not changed until the player gives the item. The buy buttons are disabled during a purchase, so we cannot buy twice by mistake. The screen tells if the purchase worked, if there are not enough coins, or if it failed.

### 6.3 HistoryActivity

One card per day (date, steps, coins earned), newest first. The steps that are not saved yet are saved before we read the history. If there is no history, a message is shown.

### 6.4 SettingsActivity

| Setting | Control | When it is applied |
|---|---|---|
| Detection sensitivity (0.5 to 3.0 m/s², step 0.1) | SeekBar | When we press **Save**, used at the next start of the tracking |
| Minimum interval between two steps (330 to 600 ms, step 10 ms) | SeekBar | When we press **Save**, used at the next start of the tracking |
| Language (French or English) | Toggle group | Immediately |
| Animal sounds | Switch | Immediately |
| Background music | Switch | Saved immediately, applied when the home screen is shown again |

### 6.5 HowItWorksActivity

A simple guide that explains the conversion rate, the daily limit, the three stages of the game, and a tip. The numbers come from `Constants`, so the text is always the same as the real rules.

---

## 7. Activity and service life-cycle

### MainActivity

| Callback | What it does |
|---|---|
| `onCreate` | Inflates the layout, finds the views, sets the listeners, checks the sensor, and sends the volume keys to the music stream |
| `onStart` | Registers the step receiver (`RECEIVER_NOT_EXPORTED`) and loads the sound effects |
| `onResume` | Starts the music, cancels the alert of the companion, refreshes the texts and the data, and puts the tracking button in the same state as the real service |
| `onStop` | Stops the music, releases the sound effects (this also stops the snore), cancels the animations and unregisters the receiver, so a hidden screen uses nothing |
| `onConfigurationChanged` | Reloads the texts and the data after a change of language or layout direction |

### When the app goes in the background

When the app is not on the screen anymore, the activity stops listening and stops its audio and animations, but `StepTrackingService` keeps counting. When the user comes back, `onResume` reads the current totals in the repository, so the steps taken in the meantime are shown.

### The other activities

- `ShopActivity` refreshes the balance and the texts in `onResume`.
- `HistoryActivity` loads its data in `onCreate`.
- The five activities have `android:configChanges="locale|layoutDirection"` in the manifest and handle these changes without being recreated. For other changes like the rotation we kept the default behavior of Android (the activity is recreated).

### StepTrackingService

| Callback | What it does |
|---|---|
| `onCreate` | Gets the repository, the preferences and the sensor, and creates the notification channel |
| `onStartCommand` | Handles the start and stop actions, and returns `START_STICKY` when tracking |
| `onDestroy` | Unregisters the sensor and the battery receiver, saves the pending steps, and updates the state |

We put `stopWithTask="false"`, so removing the app from the recent apps does not stop the service by itself. Some phone brands can still kill it.

---

## 8. Intents and broadcasts

### Explicit intents between the activities

| From | To | When |
|---|---|---|
| `MainActivity` | `ShopActivity` | Shop button |
| `MainActivity` | `HistoryActivity` | History button |
| `MainActivity` | `SettingsActivity` | Settings button |
| `MainActivity` | `HowItWorksActivity` | "How it works" button |

The other screens go back with `finish()` when we press the back arrow of the toolbar.

### Launcher intent filter

`MainActivity` is the only exported activity. It has `android.intent.action.MAIN` and `android.intent.category.LAUNCHER`.

### Intents sent to the service

| Action | Sent by | Effect |
|---|---|---|
| `com.example.pedomon.START_TRACKING` | `MainActivity` (`startForegroundService`) | Starts the tracking |
| `com.example.pedomon.STOP_TRACKING` | `MainActivity` or the Stop button of the notification | Stops the tracking |

### Pending intents

| Created by | Target | Used for |
|---|---|---|
| `StepTrackingService` | `MainActivity` | Open the app from the tracking notification |
| `StepTrackingService` | `StepTrackingService` | Stop button |
| `StepTrackingService` | `MainActivity` | Open the app from the "tracking paused" notification |
| `PetAlertWorker` | `MainActivity` | Open the app from an alert of the companion |

All of them use `FLAG_IMMUTABLE`.

### Broadcasts of the app (service to MainActivity)

| Constant | Extras | Meaning |
|---|---|---|
| `ACTION_STEP_UPDATE` | steps, balance, coins earned today | A step was counted |
| `ACTION_TRACKING_STATE` | running (boolean) | Tracking started or stopped |
| `ACTION_TRACKING_ERROR` | error message | The tracking failed |
| `ACTION_SENSOR_MISSING` | none | No accelerometer |

These broadcasts only go to our own app, with `setPackage(getPackageName())`.

### System broadcast

`Intent.ACTION_BATTERY_CHANGED` is a sticky broadcast. We read it once with `BatteryHelper.mode()` (in the music player, in the home screen for the eco label, and when the tracking starts). The service also follows it all the time while tracking, with a `BroadcastReceiver` registered at runtime.

---

## 9. Background services and threads

### 9.1 StepTrackingService (foreground service)

- Type `health` (given explicitly on Android 14 and later).
- It keeps the accelerometer listener active when the app is in the background.
- It shows an ongoing notification with the steps of the day, the balance, and a Stop button.
- That notification is updated when a step arrives, at most every 5 s (30 s in eco mode).
- Each counted step is sent to the repository, then the new totals are broadcast.
- It is a started service, so `onBind` returns `null`.

### 9.2 PetAlertWorker (WorkManager)

- It is planned in `PedomonApplication` as a unique periodic work (`pet_alerts`) every 15 minutes. Android can delay it.
- It has the constraint `setRequiresBatteryNotLow(true)`, so it does not run when the battery is low.
- It computes the current gauges of the companion but does not write them in the database.
- It sends a notification if the companion is hungry or sad.
- It waits 6 hours before sending the same alert again for the same state. When the companion is happy, this memory is reset.

### 9.3 Thread of the repository

The Room operations never run on the main thread:

- `PedomonRepository` has a single-thread `ExecutorService`, so the operations run one after the other, in order.
- The results come back to the UI with a `Handler` on the main `Looper`, using the `DataCallback<T>` interface.
- The operations with several steps (purchase, using an item, petting, saving the steps) run in Room transactions.

### 9.4 Step cache

We did not want to write in the database at every step, so the repository keeps the totals of the day in memory. When a step arrives, the cache is saved if 10 steps are waiting or if 5 seconds passed since the last save. It is also saved when the tracking stops, before a purchase, before reading the history, and when the date changes. The change of date is noticed at the next step or the next request of the summary.

---

## 10. Sensor and step detection

**Sensor:** accelerometer. In the manifest it is declared with `required="false"`, so the app can be installed on a phone without one, but then the tracking is not available.

**Sampling:** `SENSOR_DELAY_UI` in normal mode and 100 000 µs (about 10 Hz) in eco mode. Android only takes these rates as hints.

### Algorithm (`StepDetector`)

1. We compute the magnitude `sqrt(x² + y² + z²)`. This way the orientation of the phone matters less.
2. We ignore violent shocks above 35 m/s² (for example if the phone falls).
3. We estimate the gravity with a low-pass filter: `gravity = 0.8 × gravity + 0.2 × magnitude`.
4. We remove it: `linear = magnitude − gravity`.
5. A peak starts when `linear` is above the threshold.
6. A new peak can only be accepted after `linear` goes under 40% of the threshold (hysteresis).
7. The peaks in the first 500 ms are ignored (warm-up).
8. The first peak is only used as a time reference.
9. The next peaks count as a step only if the time since the previous peak is a possible walking cadence: at least the biggest value between the minimum interval of the user and `MIN_CADENCE_INTERVAL_MS`, and at most `MAX_CADENCE_INTERVAL_MS`.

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
- After the limit, the steps are still counted but we don't get more coins.
- `EconomyRules.coinsForSteps` computes `min(300, steps / 10)`. `coinDelta` only returns the coins that were not given yet, and it is never negative.

### 11.2 Companions

A new companion starts with hunger 80 and happiness 80. A higher gauge is better, so feeding raises the "hunger" gauge. Each species multiplies the basic decay speeds.

| Species | Hunger decay | Happiness decay | Character |
|---|---|---|---|
| Bear | ×1.5 | ×1.0 | Big appetite |
| Cat | ×1.2 | ×0.6 | Independent |
| Rabbit | ×0.9 | ×1.6 | Cuddly |
| Dog | ×1.3 | ×0.8 | Loyal |
| Fox | ×0.7 | ×1.3 | Free spirit |

- Basic hunger decay: 4 points per hour.
- Basic happiness decay: 2 points per hour.
- Both gauges stay between 0 and 100.

| State | Condition (`PetRules.getState`) |
|---|---|
| Hungry | Hunger under 40 |
| Sad | Happiness under 40 |
| Hungry or sad | If both are under 40, the lowest gauge decides (hungry if they are equal) |
| Happy | Both are 40 or more |

A happy companion is shown as **asleep** between 22:00 and 07:00. This only changes its look, its message and its sound (Zzz and snore). The gauges do not change.

The decay is computed with the time since `lastUpdate`, so no process has to run all the time. When the pet is only displayed, the new values are saved only if at least one minute passed.

### 11.3 Special items

| Item | Favorite of | Price | Hunger | Happiness |
|---|---|---|---|---|
| Honey pot | Bear | 30 | +25 | +5 |
| Yarn ball | Cat | 25 | 0 | +20 |
| Carrot | Rabbit | 25 | +15 | +12 |
| Chewy bone | Dog | 30 | +13 | +18 |
| Wild berries | Fox | 30 | +13 | +15 |

These are the basic effects. They are **doubled** when the item is given to its favorite species. Every species can buy every special item.

### 11.4 General items

| Item | Price | Hunger | Happiness |
|---|---|---|---|
| Biscuit | 10 | +8 | 0 |
| Kibble | 25 | +20 | 0 |
| Steak | 60 | +50 | 0 |
| Ball | 30 | 0 | +20 |
| Teddy bear | 50 | 0 | +35 |

### 11.5 Inventory

Buying an item only spends the coins and adds one copy to the inventory. Later the player presses **Give** in the inventory dialog, and the effect is applied to the companion (doubled for a favorite). The effect shown in the dialog is already the one for the current species.

### 11.6 Petting

- Tapping the companion gives +1.5 happiness and uses one charge.
- There are 10 charges at most, and one comes back every 15 seconds.
- Each successful pet plays the sound of the species and shows a heart.
- With no charge left, the companion still bounces and a message says it needs a break (shown once, until a charge is used again).

### 11.7 Removing a companion

After a confirmation, the companion is deleted. The steps and the PawCoins stay, and the player can choose a new companion.

---

## 12. Data persistence

### Room database (`pedomon.db`, version 1)

**`pets`**

| Column | Type | Description |
|---|---|---|
| id (primary key) | int | Always 1, there is only one companion |
| name | String | Name of the companion |
| hunger | float | Hunger gauge |
| happiness | float | Happiness gauge |
| lastUpdate | long | Time of the last computation (ms) |

**`wallet`**

| Column | Type | Description |
|---|---|---|
| id (primary key) | int | Always 1 |
| balance | int | PawCoins available |
| dailyEarned | int | Not used for now, the daily earnings are read in `step_history` |
| dailyDate | String | Date set when the wallet is created |

**`step_history`**

| Column | Type | Description |
|---|---|---|
| id (primary key, auto) | int | Row id |
| date (unique) | String | The day |
| steps | int | Steps of that day |
| coinsEarned | int | Coins earned that day |

### SharedPreferences

We use them for the small values: selected species, language, detection threshold, minimum interval, tracking state, petting charges, last alert of the companion, sound and music switches, and if the notification permission was already asked.

**Inventory.** The `Inventory` class keeps the number of copies of each item in the `pedomon_prefs` file, with the key `inv_<item id>` (for example `inv_biscuit`). Each item has a fixed id (`honey`, `yarn`, `carrot`, `bone`, `berries`, `biscuit`, `kibble`, `steak`, `ball`, `plush`). Its catalog has the special items of all the species and the general items, so we can list everything the player owns.

---

## 13. Permissions

| Permission | Why | Asked at runtime |
|---|---|---|
| `FOREGROUND_SERVICE` | Run the tracking service | No |
| `FOREGROUND_SERVICE_HEALTH` | Health type of the service | No |
| `ACTIVITY_RECOGNITION` | Physical activity tracking | Android 10+ |
| `POST_NOTIFICATIONS` | Tracking and companion notifications | Android 13+ |

The audio needs no permission because it only plays files that are inside the app.

We use the Activity Result API. If a needed permission is refused, the tracking does not start and a message explains why. The notification permission is also asked once when a companion is displayed for the first time.

---

## 14. Notifications

| Notification | ID | Channel | Importance |
|---|---|---|---|
| Ongoing tracking | 1001 | `pedomon_steps` | Low |
| Tracking paused (battery) | 1002 | `pedomon_steps` | Low |
| Companion hungry or sad | 2001 | `pedomon_pet` | Default |

The alert of the companion is cancelled when the app is opened.

---

## 15. Battery management

| Mode | Condition (not plugged in) | What happens |
|---|---|---|
| Normal | Above 20%, or charging | `SENSOR_DELAY_UI`, notification refresh every 5 s, music allowed |
| Low (eco) | 20% or less | About 10 Hz sampling, refresh every 30 s, "Eco mode" label, no music |
| Critical | 5% or less | The tracking stops and a notification explains why |

The mode changes while the tracking is running. When it goes from normal to eco (or back), the sensor is registered again with the new rate. After a critical stop, the tracking does not restart alone.

Other things we did to save energy:

- The sensor is completely unregistered when the tracking stops or when the battery is critical.
- The check of the companion does not run when the battery is low (`setRequiresBatteryNotLow`).
- The pending steps are saved in groups and not at each step.
- Music and sound effects are released as soon as the screen is not visible, and the music never starts in eco mode.
- The idle animations are cancelled when the screen is not visible.

---

## 16. Audio and animation

### 16.1 Sound effects (`SoundEffects`, SoundPool)

- A `SoundPool` loads the five short animal sounds and the snore once, when the home screen starts. It can play 3 sounds at the same time.
- An animal sound is played only when the pet action really worked (a charge was used), never on an empty tap.
- There must be at least 450 ms between two animal sounds, so tapping very fast does not make noise.
- The volume follows the media volume of the phone, and the volume keys of the phone control it (`setVolumeControlStream(STREAM_MUSIC)`).
- The pool is released in `onStop`, which stops every sound.

### 16.2 Background music (`MusicPlayer`, MediaPlayer)

- A `MediaPlayer` plays `music_loop.wav` in a loop at 35% volume. It is started in `onResume`.
- It does not start if the player turned the music off, if the battery is low, or if another app is already playing music (`AudioManager.isMusicActive()`).
- It is released in `onStop`, so it never plays for a screen that is hidden.

### 16.3 Idle animation and sleep

| State of the companion | Animation |
|---|---|
| Happy | Gentle bobbing  |
| Hungry | Faster and restless bobbing  |
| Sad | Small and slow bobbing  |
| Happy at night (22:00 to 07:00) | Very slow bobbing, image a bit darker, pulsing "Zzz", snoring, message "asleep" |

The animation is an infinite `ObjectAnimator` on the image. It is cancelled in `onStop` and started again in `onResume`.

### 16.4 Snore

- `updateIdleAnimation` calls `SoundEffects.startSnore` when the companion is asleep, at the same time as the "Zzz" appear, and `SoundEffects.stopSnore` when it is not asleep anymore.
- `snd_snore.wav` is repeated by the `SoundPool` (`loop = -1`) at 60% of the media volume. Its priority is the lowest, so an animal sound is never cut because of it.
- It follows the "Animal sounds" switch: nothing is played if the switch is off.
- If `startSnore` is called while the snore already plays, nothing happens. So petting or feeding a sleeping companion does not restart it. The animal sound of the petting plays on top of it.
- If the file is not loaded yet when the companion is displayed, the snore starts when the loading is finished.
- It stops when the screen is not visible, because the pool is released in `onStop`.

---

## 17. User interface and localization

- Material 3 light theme without the default action bar (`Theme.Pedomon`).
- Warm colors: brown as primary, orange as secondary, cream background.
- Cards, rounded buttons, progress bars, switches and `RecyclerView` lists.
- Vector drawables, with a happy, a hungry and a sad image for each species, and an icon for each item.
- French is the default language (`values/`) and English is in `values-en/`. The names and descriptions of the items and the traits of the species are string resources, so they are translated too.
- The language is applied with `AppCompatDelegate.setApplicationLocales`.

---

## 18. Error handling

- No accelerometer: a dialog is shown and the tracking is disabled.
- If the sensor registration or the foreground service fails: an error message is shown and the service stops.
- Database exceptions in the repository: they are logged and the callback gets `null`.
- Empty name for the companion: an error is shown in the input field.
- Not enough coins: a clear message in the shop.
- If an item cannot be given (no companion), it goes back in the inventory.
- Audio: if a sound is not loaded yet or a `MediaPlayer` cannot be created, the app just stays silent (the snore starts when its file is loaded).
- The callbacks that update dialogs or the companion check in several places that the activity is still alive.

---

## 19. Build and run

**Requirements:** Android Studio and a real Android phone. An emulator is not really enough because walking is hard to simulate.

- Minimum SDK: 26 (Android 8.0)
- Target and compile SDK: 35
- Java 17

**Steps:**

1. Get the repository: `https://github.com/thafatfoufou-web/Pedomon.git`
2. Open the project folder in Android Studio.
3. Wait for the Gradle sync.
4. Connect a phone with USB debugging on.
5. Run the project.
6. Choose a companion, press **Start tracking** and accept the permissions.

**Note about the file encoding.** The Java files have to be saved as UTF-8 **without BOM**. If a file starts with a hidden byte-order mark, `javac` does not read its `package` line and the error is "cannot find symbol class ...".

---

## 20. Manual test plan

| # | Test | Expected result |
|---|---|---|
| 1 | First launch | Choice of the species, then the naming dialog |
| 2 | Start the tracking and walk | The steps go up |
| 3 | Put the app in the background and walk | The notification and the totals keep updating |
| 4 | Turn the screen off and walk | The steps are added |
| 5 | Press Stop in the notification | The tracking stops |
| 6 | Refuse a permission | A message explains why, the tracking stays off |
| 7 | Buy with too few coins | "Not enough PawCoins" |
| 8 | Buy an item and give it | The coins go down at the purchase and the companion does not change until Give. Then the inventory goes down and the gauges go up |
| 9 | Give a favorite item | The effect is doubled |
| 10 | Tap the companion many times | Heart, sound and bounce, then the charges run out and the "needs a break" message appears |
| 11 | Change the language | The texts change between French and English, item names too |
| 12 | Simulate a low battery | Eco mode, no music, then pause at the critical level |
| 13 | Turn the sound and music switches off | Silence, and the setting is kept after restarting the app |
| 14 | Put the app in the background | The music and the animations stop |
| 15 | Set the phone clock to 23:00 with a happy companion | "Asleep" with a pulsing "Zzz" and a snore that repeats |
| 16 | Companion with low hunger and high happiness | Hungry face and "Hungry" label |
| 17 | Sleeping companion, turn the animal sounds switch off, come back to the home screen | "Zzz" but no snore |
| 18 | Sleeping companion, tap it | Animal sound and heart, and the snore keeps playing without restarting |
| 19 | Sleeping companion, open the shop or press Home | The snore stops |

We can simulate the battery levels without emptying the phone:

```
adb shell dumpsys battery unplug
adb shell dumpsys battery set level 15
adb shell dumpsys battery reset
```

---

## 21. Known limitations and future work

**Limitations**

- Detecting steps with the accelerometer is not exact. If we shake the phone with a rhythm, it can count steps.
- The first step of each walking sequence is not counted.
- If the process is killed, the steps that were not saved yet can be lost.
- The tracking does not restart alone after the phone reboots.
- On Android 13+, if the notifications are refused, the tracking cannot start either.
- Only one companion at a time.
- The music stops when the player opens another screen of the app, because the audio is linked to the home screen.
- The snore repeats without a pause while a sleeping companion is shown, and eco mode does not turn it off (only the music).
- The night is checked when the companion is displayed. If the app stays open at 22:00 or 07:00, the "Zzz" and the snore change only at the next refresh.

**Ideas to improve it**

- A daily adventure with a path, souvenirs and a streak
- A weekly chart in the history screen
- Use the step counter sensor, with the accelerometer as a backup
- Quests and a wardrobe
- A bond level and growth stages, to make the companion more personal
- Dark mode

---

## 22. Libraries, code reuse and references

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

### Assets

- All the companion images and item icons are vector drawables that we wrote for this project.
- The animal sounds and the music loop were made with a script, so we use no audio from outside.

### Documentation

- Android sensors: https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview
- Activity life-cycle: https://developer.android.com/guide/components/activities/activity-lifecycle
- Foreground services: https://developer.android.com/develop/background-work/services/fgs
- Room: https://developer.android.com/training/data-storage/room
- WorkManager: https://developer.android.com/topic/libraries/architecture/workmanager
- SoundPool: https://developer.android.com/reference/android/media/SoundPool
- MediaPlayer: https://developer.android.com/reference/android/media/MediaPlayer
- Battery status broadcast: https://developer.android.com/training/monitoring-device-state/battery-monitoring
