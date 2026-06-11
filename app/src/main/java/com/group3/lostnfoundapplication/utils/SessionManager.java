package com.group3.lostnfoundapplication.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Lightweight wrapper around SharedPreferences for the current session.
 *
 * <p>Holds the backend (MongoDB) user id of the signed-in user — the value
 * returned by GET /api/me as {@code user.userId}. This id is what posts/claims
 * reference via {@code created_by_user_id} / {@code claimant_user_id}, so it is
 * required to decide ownership (e.g. hiding the "Tạo Claim" button on your own
 * post). It is NOT the Firebase UID.</p>
 *
 * <p>Populate this once the backend login / token-exchange is wired (a separate
 * auth task). Until then {@link #getUserId(Context)} returns null and callers
 * should degrade gracefully.</p>
 */
public final class SessionManager {

    private static final String PREFS = "lnf_session";
    private static final String KEY_USER_ID = "backend_user_id";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private SessionManager() {}

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** @return the backend user id, or null if not signed in / not yet known. */
    public static String getUserId(Context context) {
        return prefs(context).getString(KEY_USER_ID, null);
    }

    public static void setUserId(Context context, String userId) {
        prefs(context).edit().putString(KEY_USER_ID, userId).apply();
    }

    /** @return the JWT token, or null if not signed in. */
    public static String getAuthToken(Context context) {
        return prefs(context).getString(KEY_AUTH_TOKEN, null);
    }

    public static void setAuthToken(Context context, String token) {
        prefs(context).edit().putString(KEY_AUTH_TOKEN, token).apply();
    }

    /** Saves both token and user ID at once to keep logic unified. */
    public static void saveSession(Context context, String token, String userId) {
        prefs(context).edit()
                .putString(KEY_AUTH_TOKEN, token)
                .putString(KEY_USER_ID, userId)
                .apply();
    }

    public static boolean isLoggedIn(Context context) {
        return getAuthToken(context) != null && getUserId(context) != null;
    }

    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }
}
