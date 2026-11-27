package com.verops.jxs.data;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public class SettingsStorage {
    private static final String PREFS_NAME = "verops_settings";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_DEMO_MODE = "demo_mode";
    private static final String KEY_LOW_OVERHEAD = "low_overhead_glass";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_DEFAULT_TARGET = "default_deploy_target";

    private final SharedPreferences prefs;

    public SettingsStorage(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public void applyTheme() {
        AppCompatDelegate.setDefaultNightMode(getThemeMode());
    }

    public boolean isDemoMode() {
        return prefs.getBoolean(KEY_DEMO_MODE, false);
    }

    public void setDemoMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply();
    }

    public boolean isLowOverheadMode() {
        return prefs.getBoolean(KEY_LOW_OVERHEAD, false);
    }

    public void setLowOverheadMode(boolean lowOverhead) {
        prefs.edit().putBoolean(KEY_LOW_OVERHEAD, lowOverhead).apply();
    }

    public boolean isOnboardingDone() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingDone(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public String getDefaultTarget() {
        return prefs.getString(KEY_DEFAULT_TARGET, "production");
    }

    public void setDefaultTarget(String target) {
        prefs.edit().putString(KEY_DEFAULT_TARGET, target).apply();
    }
}
