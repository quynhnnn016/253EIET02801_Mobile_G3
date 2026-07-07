package com.group3.lostnfoundapplication.utils;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import com.group3.lostnfoundapplication.R;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Shared, localized rendering helpers for posts so the feed card and the detail
 * screen stay consistent. All user-facing text comes from string resources
 * (English default + values-vi), so the app follows the device language.
 */
public final class PostUiHelper {

    private PostUiHelper() { }

    /** Maps a backend category value to a localized display label. The switch is keyed on the
     *  canonical backend strings (see R.array.category_items); legacy English keys from older
     *  app builds are still recognised. Unknown values are shown verbatim. */
    public static String categoryDisplayName(Context ctx, String category) {
        if (category == null) return ctx.getString(R.string.cat_other);
        switch (category.trim()) {
            case "Thiết bị điện tử":      case "electronics": return ctx.getString(R.string.cat_electronics);
            case "Ví tiền":               case "wallets":     return ctx.getString(R.string.cat_wallets);
            case "Giấy tờ":               case "documents":   return ctx.getString(R.string.cat_documents);
            case "Chìa khóa":             case "keys":        return ctx.getString(R.string.cat_keys);
            case "Túi xách & Hành lý":                        return ctx.getString(R.string.cat_bags);
            case "Trang sức & Phụ kiện":  case "clothing":    return ctx.getString(R.string.cat_jewelry);
            case "Thể thao & Ngoài trời":                     return ctx.getString(R.string.cat_sports);
            case "Khác":                  case "other": case "others": return ctx.getString(R.string.cat_other);
            default:
                return category; // unknown/legacy value — display as stored
        }
    }

    /** Localized relative time (e.g. "5 minutes ago") for an ISO-8601 timestamp. */
    public static String relativeTime(Context ctx, String isoString) {
        if (isoString == null || isoString.isEmpty()) return ctx.getString(R.string.time_just_now);
        try {
            Instant instant = Instant.parse(isoString);
            long diff = System.currentTimeMillis() - instant.toEpochMilli();
            if (diff < 0) diff = 0;

            long minutes = diff / (60 * 1000);
            long hours = diff / (60 * 60 * 1000);
            long days = diff / (24 * 60 * 60 * 1000);

            if (minutes < 1) {
                return ctx.getString(R.string.time_just_now);
            } else if (minutes < 60) {
                return ctx.getResources().getQuantityString(
                        R.plurals.time_minutes_ago, (int) minutes, (int) minutes);
            } else if (hours < 24) {
                return ctx.getResources().getQuantityString(
                        R.plurals.time_hours_ago, (int) hours, (int) hours);
            } else if (days < 7) {
                return ctx.getResources().getQuantityString(
                        R.plurals.time_days_ago, (int) days, (int) days);
            } else {
                return DateTimeFormatter.ofPattern("dd/MM/yyyy")
                        .withZone(ZoneId.systemDefault())
                        .format(instant);
            }
        } catch (Exception e) {
            try {
                return isoString.split("T")[0];
            } catch (Exception ex) {
                return ctx.getString(R.string.time_just_now);
            }
        }
    }

    /** Sets the LOST/FOUND type badge text (localized) and color. */
    public static void applyTypeBadge(TextView badge, String type) {
        Context ctx = badge.getContext();
        String t = type != null ? type.toLowerCase().trim() : "";
        switch (t) {
            case "lost":
                badge.setText(ctx.getString(R.string.badge_lost));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E53935")));
                break;
            case "found":
                badge.setText(ctx.getString(R.string.badge_found));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4CAF50")));
                break;
            default:
                badge.setText(t.toUpperCase());
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575")));
                break;
        }
        badge.setTextColor(Color.WHITE);
    }

    /**
     * Sets the status badge text (localized) and color.
     *
     * @param hideWhenApproved when true, an APPROVED status hides the badge
     *                         entirely (the feed only shows approved posts, so
     *                         the "Open" badge there is redundant).
     */
    public static void applyStatusBadge(TextView badge, String status, boolean hideWhenApproved) {
        Context ctx = badge.getContext();
        String s = status != null ? status.toUpperCase().trim() : "";

        if (s.isEmpty() || (hideWhenApproved && "APPROVED".equals(s))) {
            badge.setVisibility(View.GONE);
            return;
        }
        badge.setVisibility(View.VISIBLE);
        badge.setTextColor(Color.WHITE);

        switch (s) {
            case "APPROVED":
                badge.setText(ctx.getString(R.string.status_approved));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#43A047")));
                break;
            case "NEEDS_UPDATE":
                badge.setText(ctx.getString(R.string.status_needs_update));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF9800")));
                break;
            case "PENDING_SYSTEM":
            case "PENDING_ADMIN":
                badge.setText(ctx.getString(R.string.status_pending));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00ACC1")));
                break;
            case "RETURNED":
                badge.setText(ctx.getString(R.string.status_returned));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#8E24AA")));
                break;
            case "REJECTED":
                badge.setText(ctx.getString(R.string.status_rejected));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E53935")));
                break;
            case "ARCHIVED":
                badge.setText(ctx.getString(R.string.status_archived));
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575")));
                break;
            default:
                badge.setText(s);
                badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#757575")));
                break;
        }
    }
}
