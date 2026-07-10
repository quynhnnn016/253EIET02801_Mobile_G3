package com.group3.lostnfoundapplication.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Lightweight wrapper around SharedPreferences for the current session.
 *
 * <p>Stores the JWT token, backend user-id, and basic profile fields (name,
 * email, phone) so the Profile screen can show something immediately while
 * the {@code GET /users/profile} call is still in-flight.</p>
 */
public final class SessionManager {

    private static final String PREFS         = "lnf_session";
    private static final String KEY_USER_ID   = "backend_user_id";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_NAME      = "user_name";
    private static final String KEY_EMAIL     = "user_email";
    private static final String KEY_PHONE     = "user_phone";
    private static final String KEY_PHOTO_URL = "user_photo_url";
    private static final String KEY_SUBSCRIPTION_TIER = "subscription_tier";
    private static final String KEY_ROLE      = "user_role";

    private SessionManager() {}

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ── Token ─────────────────────────────────────────────────────────────────

    /** @return the JWT token, or null if not signed in. */
    public static String getAuthToken(Context context) {
        return prefs(context).getString(KEY_AUTH_TOKEN, null);
    }

    public static void setAuthToken(Context context, String token) {
        prefs(context).edit().putString(KEY_AUTH_TOKEN, token).apply();
    }

    // ── User ID ───────────────────────────────────────────────────────────────

    /** @return the backend user id, or null if not signed in / not yet known. */
    public static String getUserId(Context context) {
        return prefs(context).getString(KEY_USER_ID, null);
    }

    public static void setUserId(Context context, String userId) {
        prefs(context).edit().putString(KEY_USER_ID, userId).apply();
    }

    // ── Profile fields ────────────────────────────────────────────────────────

    public static String getUserName(Context context) {
        return prefs(context).getString(KEY_NAME, null);
    }

    public static String getUserEmail(Context context) {
        return prefs(context).getString(KEY_EMAIL, null);
    }

    public static String getUserPhone(Context context) {
        return prefs(context).getString(KEY_PHONE, null);
    }

    public static String getUserPhotoUrl(Context context) {
        return prefs(context).getString(KEY_PHOTO_URL, null);
    }

    public static String getUserSubscriptionTier(Context context) {
        return prefs(context).getString(KEY_SUBSCRIPTION_TIER, null);
    }

    public static void saveUserSubscriptionTier(Context context, String tier) {
        prefs(context).edit().putString(KEY_SUBSCRIPTION_TIER, tier).apply();
    }

    // ── Role ──────────────────────────────────────────────────────────────────

    /** @return backend role ("ADMIN" | "USER"), or null if unknown. */
    public static String getUserRole(Context context) {
        return prefs(context).getString(KEY_ROLE, null);
    }

    public static void setUserRole(Context context, String role) {
        if (role != null) prefs(context).edit().putString(KEY_ROLE, role).apply();
    }

    /** True when the signed-in user is an ADMIN (leader/CEO — may send broadcasts). */
    public static boolean isAdmin(Context context) {
        return "ADMIN".equalsIgnoreCase(getUserRole(context));
    }

    // ── Bulk saves ────────────────────────────────────────────────────────────

    /**
     * Saves token + userId in one atomic write.
     * Called immediately after a successful login before profile data is available.
     */
    public static void saveSession(Context context, String token, String userId) {
        prefs(context).edit()
                .putString(KEY_AUTH_TOKEN, token)
                .putString(KEY_USER_ID, userId)
                .apply();
    }

    /**
     * Saves the richer user profile fields returned by login or GET /users/profile.
     * Silently skips null values so existing data is not overwritten by partial responses.
     */
    public static void saveUserProfile(Context context,
                                       String name, String email,
                                       String phone, String photoUrl) {
        SharedPreferences.Editor ed = prefs(context).edit();
        if (name     != null) ed.putString(KEY_NAME,      name);
        if (email    != null) ed.putString(KEY_EMAIL,     email);
        if (phone    != null) ed.putString(KEY_PHONE,     phone);
        if (photoUrl != null) ed.putString(KEY_PHOTO_URL, photoUrl);
        ed.apply();
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    public static boolean isLoggedIn(Context context) {
        return getAuthToken(context) != null && getUserId(context) != null;
    }

    /** Clears the entire session (called on logout). */
    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }
}
