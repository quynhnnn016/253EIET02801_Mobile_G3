package com.group3.lostnfoundapplication.fragments;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.adapters.MockOrderAdapter;
import com.group3.lostnfoundapplication.models.MockOrder;
import com.group3.lostnfoundapplication.utils.OrderStore;

import java.util.List;

/**
 * Profile → Orders tab. Lists the device-local mock orders saved by
 * {@link OrderStore}; there is no order backend. Reloads on every resume so the
 * time-derived status ({@link MockOrder#getComputedStatus()}) stays current.
 */
public class OrdersFragment extends Fragment {

    private RecyclerView rvOrders;
    private View llEmpty;
    private View layoutHeader;
    private TextView tvCount;
    private MaterialButton btnClear;
    private MockOrderAdapter adapter;

    /** Re-binds periodically so time-derived statuses advance while the tab is open. */
    private static final long REFRESH_INTERVAL_MS = 20_000L;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTick = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) return;
            loadOrders();
            refreshHandler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_orders, container, false);

        rvOrders     = view.findViewById(R.id.rvOrders);
        llEmpty      = view.findViewById(R.id.llOrderEmpty);
        layoutHeader = view.findViewById(R.id.layoutOrderHeader);
        tvCount      = view.findViewById(R.id.tvOrderCount);
        btnClear     = view.findViewById(R.id.btnClearOrders);

        adapter = new MockOrderAdapter();
        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setAdapter(adapter);

        btnClear.setOnClickListener(v -> confirmClear());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadOrders();
        refreshHandler.postDelayed(refreshTick, REFRESH_INTERVAL_MS);
    }

    @Override
    public void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshTick);
    }

    private void loadOrders() {
        List<MockOrder> orders = OrderStore.getOrders(requireContext());
        adapter.setOrders(orders);

        boolean empty = orders.isEmpty();
        llEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvOrders.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutHeader.setVisibility(empty ? View.GONE : View.VISIBLE);

        if (!empty) {
            tvCount.setText(getResources().getQuantityString(
                    R.plurals.order_count, orders.size(), orders.size()));
        }
    }

    private void confirmClear() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.order_clear_all)
                .setMessage(R.string.order_clear_confirm)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.order_clear_all, (d, w) -> {
                    OrderStore.clearAll(requireContext());
                    loadOrders();
                })
                .show();
    }
}
