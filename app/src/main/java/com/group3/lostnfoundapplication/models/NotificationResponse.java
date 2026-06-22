package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Wrapper for the notification list response from the backend.
 * Endpoint GET /notifications returns {"notifications": [...], "unreadCount": X}
 */
public class NotificationResponse {

    @SerializedName("notifications")
    private List<Notification> notifications;

    @SerializedName("unreadCount")
    private int unreadCount;

    public NotificationResponse() {}

    public List<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(List<Notification> notifications) {
        this.notifications = notifications;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }
}
