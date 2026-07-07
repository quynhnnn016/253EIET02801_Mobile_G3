package com.group3.lostnfoundapplication.utils;

import android.content.Context;

import com.group3.lostnfoundapplication.R;

/**
 * Maps backend category keys (see {@link PostUiHelper#categoryDisplayName}) to the
 * chip icon shown on the merged Home + Search screen.
 */
public final class CategoryUtils {

    private CategoryUtils() { }

    /** Returns the chip icon drawable resId for a category value ("all" for the unfiltered chip).
     *  Keyed on the canonical backend category strings (see R.array.category_items); legacy
     *  English keys from older app builds are kept so old posts still show an icon. */
    public static int iconFor(String category) {
        if (category == null) return R.drawable.ic_cat_other;
        switch (category.trim()) {
            case "all":                                       return R.drawable.ic_cat_all;
            case "Thiết bị điện tử":      case "electronics": return R.drawable.ic_cat_electronics;
            case "Ví tiền":               case "wallets":     return R.drawable.ic_cat_wallets;
            case "Giấy tờ":               case "documents":   return R.drawable.ic_cat_documents;
            case "Chìa khóa":             case "keys":        return R.drawable.ic_cat_keys;
            case "Túi xách & Hành lý":                        return R.drawable.ic_cat_bags;
            case "Trang sức & Phụ kiện":  case "clothing":    return R.drawable.ic_cat_jewelry;
            case "Thể thao & Ngoài trời":                     return R.drawable.ic_cat_sports;
            case "Khác":                  case "other": case "others":
            default:                                          return R.drawable.ic_cat_other;
        }
    }

    /** Localized label for a category chip ("all" gets the generic "All" string). */
    public static String labelFor(Context ctx, String category) {
        if ("all".equalsIgnoreCase(category)) return ctx.getString(R.string.filter_all);
        return PostUiHelper.categoryDisplayName(ctx, category);
    }
}
