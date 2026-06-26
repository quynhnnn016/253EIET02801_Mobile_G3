package com.group3.lostnfoundapplication.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.group3.lostnfoundapplication.models.MockOrder;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * On-device store for {@link MockOrder}s, backed by SharedPreferences (JSON via
 * Gson). There is no order backend — this only persists the demo's purchase
 * history so it survives app restarts.
 *
 * <p>Orders are kept newest-first: {@link #saveOrder} prepends, and
 * {@link #getOrders} returns them in that order.</p>
 */
public final class OrderStore {

    private OrderStore() { }

    private static final String PREFS_NAME = "lnf_orders_prefs";
    private static final String KEY_ORDERS = "lnf_mock_orders";

    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<MockOrder>>() {}.getType();

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Persists a new order at the front of the list (most recent first). */
    public static void saveOrder(Context ctx, MockOrder order) {
        if (ctx == null || order == null) return;
        List<MockOrder> orders = getOrders(ctx);
        orders.add(0, order);
        prefs(ctx).edit().putString(KEY_ORDERS, GSON.toJson(orders, LIST_TYPE)).apply();
    }

    /** Returns all stored orders (newest first), or an empty mutable list. */
    public static List<MockOrder> getOrders(Context ctx) {
        if (ctx == null) return new ArrayList<>();
        String json = prefs(ctx).getString(KEY_ORDERS, null);
        if (json == null || json.isEmpty()) return new ArrayList<>();
        try {
            List<MockOrder> orders = GSON.fromJson(json, LIST_TYPE);
            return orders != null ? orders : new ArrayList<>();
        } catch (Exception e) {
            // Corrupt/legacy payload — start clean rather than crash.
            return new ArrayList<>();
        }
    }

    /** Removes all stored orders. */
    public static void clearAll(Context ctx) {
        if (ctx == null) return;
        prefs(ctx).edit().remove(KEY_ORDERS).apply();
    }
}
