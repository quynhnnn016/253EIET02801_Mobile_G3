package com.group3.lostnfoundapplication.adapters;

import android.content.res.ColorStateList;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.MockOrder;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders {@link MockOrder}s in the Profile → Orders tab. The status shown is
 * recomputed from each order's age via {@link MockOrder#getComputedStatus()} every
 * time the list is (re)bound, so revisiting the tab reflects the latest stage.
 */
public class MockOrderAdapter extends RecyclerView.Adapter<MockOrderAdapter.OrderViewHolder> {

    private final List<MockOrder> orders = new ArrayList<>();

    public void setOrders(List<MockOrder> newOrders) {
        orders.clear();
        if (newOrders != null) orders.addAll(newOrders);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mock_order, parent, false);
        return new OrderViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        holder.bind(orders.get(position));
    }

    @Override
    public int getItemCount() { return orders.size(); }

    static class OrderViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivImage;
        private final TextView tvName, tvPrice, tvTime, tvStatus;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage  = itemView.findViewById(R.id.ivOrderImage);
            tvName   = itemView.findViewById(R.id.tvOrderName);
            tvPrice  = itemView.findViewById(R.id.tvOrderPrice);
            tvTime   = itemView.findViewById(R.id.tvOrderTime);
            tvStatus = itemView.findViewById(R.id.tvOrderStatus);
        }

        void bind(MockOrder order) {
            tvName.setText(order.getProductName());

            String price = order.getPriceDisplay();
            tvPrice.setText(price != null && !price.trim().isEmpty()
                    ? price
                    : itemView.getContext().getString(R.string.affiliate_price_unknown));

            tvTime.setText(DateUtils.getRelativeTimeSpanString(
                    order.getTimestamp(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS));

            applyStatus(order.getComputedStatus());

            Glide.with(itemView.getContext())
                    .load(order.getImageUrl())
                    .transform(new CenterCrop(), new RoundedCorners(10))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivImage);
        }

        private void applyStatus(String status) {
            int labelRes;
            int color;
            switch (status) {
                case MockOrder.STATUS_PENDING:
                    labelRes = R.string.order_status_pending;
                    color = 0xFFF9A825; // amber
                    break;
                case MockOrder.STATUS_PROCESSING:
                    labelRes = R.string.order_status_processing;
                    color = 0xFF1565C0; // blue
                    break;
                default:
                    labelRes = R.string.order_status_delivered;
                    color = 0xFF2E7D32; // green
                    break;
            }
            tvStatus.setText(labelRes);
            tvStatus.setBackgroundTintList(ColorStateList.valueOf(color));
        }
    }
}
