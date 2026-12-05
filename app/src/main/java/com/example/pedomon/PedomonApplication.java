package com.example.pedomon;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.pedomon.services.PetAlertWorker;
import com.example.pedomon.utils.Constants;

import java.util.concurrent.TimeUnit;

public class PedomonApplication extends Application {

    public static void applyLanguage(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(
                Constants.PREFS_NAME, Context.MODE_PRIVATE);
        String language = preferences.getString(
                Constants.KEY_LANGUAGE, Constants.LANGUAGE_FRENCH);
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        applyLanguage(this);

        PeriodicWorkRequest alerts = new PeriodicWorkRequest.Builder(
                PetAlertWorker.class, 15, TimeUnit.MINUTES).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "pet_alerts", ExistingPeriodicWorkPolicy.KEEP, alerts);
    }
}