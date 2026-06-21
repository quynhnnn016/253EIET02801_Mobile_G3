package com.group3.lostnfoundapplication.utils;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Central control for the app's EN/VI language switch.
 *
 * <p>Uses AndroidX's per-app language API ({@code AppCompatDelegate.setApplicationLocales}),
 * which on API 33+ delegates to the OS per-app language setting and on older devices is
 * backed by AndroidX's own storage. Persistence across app restarts on API &lt; 33 is
 * handled automatically by registering {@code AppLocalesMetadataHolderService} with
 * {@code autoStoreLocales=true} in AndroidManifest.xml — no manual SharedPreferences needed.</p>
 *
 * <p>Calling {@link #setLanguage} recreates the locale-aware UI (current activity)
 * automatically; callers don't need to call {@code recreate()} themselves.</p>
 */
public final class LocaleUtils {

    private LocaleUtils() { }

    public static final String LANG_EN = "en";
    public static final String LANG_VI = "vi";

    /** Switches the app's display language to {@code "en"} or {@code "vi"}. */
    public static void setLanguage(String languageCode) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageCode));
    }

    /**
     * Returns the currently active language code. If the user hasn't explicitly
     * chosen one yet (app is following the device's system locale), falls back to
     * the device locale so the toggle reflects what's actually on screen.
     */
    public static String getCurrentLanguage() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        Locale locale = !locales.isEmpty() ? locales.get(0) : Locale.getDefault();
        return (locale != null && LANG_EN.equalsIgnoreCase(locale.getLanguage())) ? LANG_EN : LANG_VI;
    }

    public static boolean isEnglish() {
        return LANG_EN.equals(getCurrentLanguage());
    }
}
