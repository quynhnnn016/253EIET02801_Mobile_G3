package com.group3.lostnfoundapplication.adapters;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.models.Notification;
import com.group3.lostnfoundapplication.utils.PostUiHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the notification list.
 * Each item shows an icon (based on type), title, message, relative time,
 * and a "Mới" (New) badge for unread notifications.
 */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    private final List<Notification> notifications = new ArrayList<>();
    private final OnNotificationClickListener clickListener;

    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification, int position);
    }

    public NotificationAdapter(OnNotificationClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        holder.bind(notifications.get(position), clickListener, position);
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    /** Sets the full list of notifications. */
    public void setNotifications(List<Notification> list) {
        this.notifications.clear();
        if (list != null) {
            this.notifications.addAll(list);
        }
        notifyDataSetChanged();
    }

    /** Marks a single notification as read in the adapter data and updates UI. */
    public void markAsRead(int position) {
        if (position >= 0 && position < notifications.size()) {
            notifications.get(position).setRead(true);
            notifyItemChanged(position);
        }
    }

    /** Marks all notifications as read and refreshes entire list. */
    public void markAllAsRead() {
        for (Notification n : notifications) {
            n.setRead(true);
        }
        notifyDataSetChanged();
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {

        private final LinearLayout layoutItem;
        private final View viewIconBg;
        private final ImageView ivIcon;
        private final TextView tvTitle;
        private final TextView tvMessage;
        private final TextView tvTime;
        private final TextView tvNewBadge;

        NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutItem  = itemView.findViewById(R.id.layoutNotificationItem);
            viewIconBg  = itemView.findViewById(R.id.viewIconBg);
            ivIcon      = itemView.findViewById(R.id.ivNotificationIcon);
            tvTitle     = itemView.findViewById(R.id.tvNotificationTitle);
            tvMessage   = itemView.findViewById(R.id.tvNotificationMessage);
            tvTime      = itemView.findViewById(R.id.tvNotificationTime);
            tvNewBadge  = itemView.findViewById(R.id.tvNewBadge);
        }

        void bind(Notification notification, OnNotificationClickListener listener, int position) {
            // Set content
            tvTitle.setText(notification.getTitle() != null ? notification.getTitle() : "");
            tvMessage.setText(notification.getMessage() != null ? notification.getMessage() : "");
            tvTime.setText(PostUiHelper.relativeTime(itemView.getContext(), notification.getCreatedAt()));

            // Icon based on type
            String type = notification.getType() != null ? notification.getType().toLowerCase() : "";
            if (type.contains("claim")) {
                ivIcon.setImageResource(R.drawable.ic_assignment);
                viewIconBg.setBackgroundResource(R.drawable.circle_green_bg);
            } else {
                ivIcon.setImageResource(R.drawable.ic_article);
                viewIconBg.setBackgroundResource(R.drawable.circle_blue_bg);
            }

            // Unread styling
            boolean isUnread = !notification.isRead();
            if (isUnread) {
                tvTitle.setTypeface(null, Typeface.BOLD);
                tvMessage.setTypeface(null, Typeface.BOLD);
                tvNewBadge.setVisibility(View.VISIBLE);
                layoutItem.setBackgroundResource(R.drawable.bg_notification_unread);
            } else {
                tvTitle.setTypeface(null, Typeface.NORMAL);
                tvMessage.setTypeface(null, Typeface.NORMAL);
                tvNewBadge.setVisibility(View.GONE);
                layoutItem.setBackgroundColor(0xFFFFFFFF); // white
            }

            // Click listener — use getBindingAdapterPosition() to avoid stale captured position
            itemView.setOnClickListener(v -> {
                int adapterPos = getBindingAdapterPosition();
                if (listener != null && adapterPos != RecyclerView.NO_ID) {
                    listener.onNotificationClick(notification, adapterPos);
                }
            });
        }
    }
}
