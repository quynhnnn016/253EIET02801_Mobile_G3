package com.group3.lostnfoundapplication.utils;

import android.graphics.Color;

/**
 * Single source of truth for subscription tiers on the client.
 *
 * <p>Tiers and per-tier claim limits agreed with T3's Phase-3 backend:
 * FREE = 3 claim slots, PRO = 10, PREMIUM = unlimited. Anything unknown/absent
 * is treated as FREE so the UI is safe before the backend ships.</p>
 */
public final class SubscriptionUtils {

    private SubscriptionUtils() { }

    public static final String TIER_FREE    = "FREE";
    public static final String TIER_PRO     = "PRO";
    public static final String TIER_PREMIUM = "PREMIUM";

    /** Sentinel returned by {@link #claimLimit(String)} for an unlimited tier. */
    public static final int UNLIMITED = -1;

    /** Normalises any value (null, lower-case, unknown) to a known tier, default FREE. */
    public static String normalize(String tier) {
        if (tier == null) return TIER_FREE;
        switch (tier.trim().toUpperCase()) {
            case TIER_PREMIUM: return TIER_PREMIUM;
            case TIER_PRO:     return TIER_PRO;
            default:           return TIER_FREE;
        }
    }

    /** Ordering for upgrade/downgrade comparisons: FREE=0, PRO=1, PREMIUM=2. */
    public static int rank(String tier) {
        switch (normalize(tier)) {
            case TIER_PREMIUM: return 2;
            case TIER_PRO:     return 1;
            default:           return 0;
        }
    }

    /** Claim slots allowed for the tier, or {@link #UNLIMITED}. */
    public static int claimLimit(String tier) {
        switch (normalize(tier)) {
            case TIER_PREMIUM: return UNLIMITED;
            case TIER_PRO:     return 10;
            default:           return 3;
        }
    }

    /** True for PRO/PREMIUM (used to decide whether to show a badge). */
    public static boolean isPaid(String tier) {
        return rank(tier) >= 1;
    }

    /** Accent colour for a tier badge (gold PRO, purple PREMIUM, grey FREE). */
    public static int badgeColor(String tier) {
        switch (normalize(tier)) {
            case TIER_PREMIUM: return Color.parseColor("#6A1B9A");
            case TIER_PRO:     return Color.parseColor("#F9A825");
            default:           return Color.parseColor("#9E9E9E");
        }
    }
}
