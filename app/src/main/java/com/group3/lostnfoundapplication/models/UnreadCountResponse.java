package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Response model for GET /notifications/unread-count.
 * The backend returns { "count": N }.
 */
public class UnreadCountResponse {

    @SerializedName("count")
    private int count;

    public UnreadCountResponse() {}

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
}
