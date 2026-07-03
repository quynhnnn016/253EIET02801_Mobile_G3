package com.group3.lostnfoundapplication.utils;

import android.content.Context;

import com.group3.lostnfoundapplication.R;

/**
 * Maps backend category keys (see {@link PostUiHelper#categoryDisplayName}) to the
 * chip icon shown on the merged Home + Search screen.
 */
public final class CategoryUtils {

    private CategoryUtils() { }

    /** Returns the chip icon drawable resId for a category key ("all" for the unfiltered chip). */
    public static int iconFor(String category) {
        if (category == null) return R.drawable.ic_cat_other;
        switch (category.toLowerCase().trim()) {
            case "all":         return R.drawable.ic_cat_all;
            case "electronics": return R.drawable.ic_cat_electronics;
            case "clothing":    return R.drawable.ic_cat_clothing;
            case "documents":   return R.drawable.ic_cat_documents;
            case "keys":        return R.drawable.ic_cat_keys;
            case "pets":        return R.drawable.ic_cat_pets;
            case "wallets":     return R.drawable.ic_cat_wallets;
            case "others":
            case "other":
            default:            return R.drawable.ic_cat_other;
        }
    }

    /** Localized label for a category chip ("all" gets the generic "All" string). */
    public static String labelFor(Context ctx, String category) {
        if ("all".equalsIgnoreCase(category)) return ctx.getString(R.string.filter_all);
        return PostUiHelper.categoryDisplayName(ctx, category);
    }
}
