package com.group3.lostnfoundapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.BroadcastCustomersResponse.Customer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checkbox list of customers for the broadcast recipient picker
 * (AdminBroadcastActivity, target = SELECTED).
 */
public class BroadcastCustomerAdapter
        extends RecyclerView.Adapter<BroadcastCustomerAdapter.VH> {

    private final List<Customer> customers = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();

    public void setCustomers(List<Customer> items) {
        customers.clear();
        if (items != null) customers.addAll(items);
        selectedIds.clear();
        notifyDataSetChanged();
    }

    /** IDs of the currently checked customers. */
    public List<String> getSelectedIds() {
        return new ArrayList<>(selectedIds);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_broadcast_customer, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Customer c = customers.get(position);
        holder.tvName.setText(c.getName() != null && !c.getName().isEmpty()
                ? c.getName() : c.getUsername());
        holder.tvEmail.setText(c.getEmail());
        holder.tvDevices.setText(holder.itemView.getContext()
                .getString(R.string.broadcast_devices_fmt, c.getDeviceCount()));
        holder.cbSelected.setChecked(selectedIds.contains(c.getId()));

        holder.itemView.setOnClickListener(v -> {
            if (selectedIds.contains(c.getId())) {
                selectedIds.remove(c.getId());
            } else {
                selectedIds.add(c.getId());
            }
            notifyItemChanged(holder.getBindingAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return customers.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final CheckBox cbSelected;
        final TextView tvName;
        final TextView tvEmail;
        final TextView tvDevices;

        VH(@NonNull View itemView) {
            super(itemView);
            cbSelected = itemView.findViewById(R.id.cbSelected);
            tvName     = itemView.findViewById(R.id.tvCustomerName);
            tvEmail    = itemView.findViewById(R.id.tvCustomerEmail);
            tvDevices  = itemView.findViewById(R.id.tvDeviceCount);
        }
    }
}
