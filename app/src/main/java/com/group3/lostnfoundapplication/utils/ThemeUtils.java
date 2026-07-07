package com.group3.lostnfoundapplication.utils;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Central control for the app's light / dark theme, mirroring {@link LocaleUtils} for language.
 *
 * <p>The chosen mode is persisted in SharedPreferences and applied via
 * {@link AppCompatDelegate#setDefaultNightMode(int)}. Unlike the per-app locale API, night mode
 * is <b>not</b> auto-restored across process restarts, so {@link #applySaved(Context)} must be
 * called once from {@code MyApplication.onCreate()}. Changing the mode recreates the visible
 * activity automatically, so callers don't need to call {@code recreate()} themselves.</p>
 */
public final class ThemeUtils {

    private ThemeUtils() { }

    private static final String PREF = "settings_prefs";
    private static final String KEY_MODE = "theme_mode";

    /** Stored mode values (also used directly as single-choice dialog indices). */
    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT  = 1;
    public static final int MODE_DARK   = 2;

    /** Returns the saved theme mode (defaults to {@link #MODE_SYSTEM}). */
    public static int getSavedMode(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_MODE, MODE_SYSTEM);
    }

    /** Persists the mode and applies it immediately (recreates the current activity). */
    public static void setMode(Context ctx, int mode) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putInt(KEY_MODE, mode).apply();
        apply(mode);
    }

    /** Re-applies the persisted mode; call once from {@code Application.onCreate()}. */
    public static void applySaved(Context ctx) {
        apply(getSavedMode(ctx));
    }

    private static void apply(int mode) {
        int nightMode;
        switch (mode) {
            case MODE_LIGHT: nightMode = AppCompatDelegate.MODE_NIGHT_NO;  break;
            case MODE_DARK:  nightMode = AppCompatDelegate.MODE_NIGHT_YES; break;
            default:         nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }
}
