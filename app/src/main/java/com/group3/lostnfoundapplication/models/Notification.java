package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Model for a notification returned by the backend.
 * Typical types: "claim" (someone claimed a post) or "post" (post status change).
 */
public class Notification {

    @SerializedName("_id")
    private String id;

    @SerializedName("type")
    private String type;

    @SerializedName("title")
    private String title;

    @SerializedName("message")
    private String message;

    @SerializedName(value = "is_read", alternate = {"isRead"})
    private boolean isRead;

    /** The related entity ID — could be a post ID or claim ID depending on type. */
    @SerializedName(value = "related_id", alternate = {"relatedId", "postId", "post_id", "claim_id", "claimId"})
    private String relatedId;

    @SerializedName(value = "created_at", alternate = {"createdAt"})
    private String createdAt;

    public Notification() {}

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getId() { return id; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public boolean isRead() { return isRead; }
    public String getRelatedId() { return relatedId; }
    public String getCreatedAt() { return createdAt; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(String id) { this.id = id; }
    public void setType(String type) { this.type = type; }
    public void setTitle(String title) { this.title = title; }
    public void setMessage(String message) { this.message = message; }
    public void setRead(boolean read) { isRead = read; }
    public void setRelatedId(String relatedId) { this.relatedId = relatedId; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
