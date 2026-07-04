package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Lightweight user info embedded in a {@link Conversation}, matching the shape
 * returned by {@code ChatService.listConversations()} on the backend.
 */
public class ChatParticipant {

    @SerializedName("userId")
    private String userId;

    @SerializedName("name")
    private String name;

    @SerializedName("username")
    private String username;

    @SerializedName("isOnline")
    private boolean online;

    @SerializedName("lastSeenAt")
    private String lastSeenAt;

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getUsername() { return username; }
    public boolean isOnline() { return online; }
    public String getLastSeenAt() { return lastSeenAt; }
}
