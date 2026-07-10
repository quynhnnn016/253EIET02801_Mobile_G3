package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Represents an application user.
 * Fields are matched to the backend JSON schema; @SerializedName is applied
 * wherever the Java field name differs from the JSON key.
 */
public class User {

    /**
     * MongoDB _id. The key varies by endpoint: login returns "id", most endpoints
     * return "_id", and GET/PATCH /api/me returns "userId".
     */
    @SerializedName(value = "_id", alternate = {"id", "userId"})
    private String uid;

    @SerializedName("name")
    private String displayName;

    @SerializedName("email")
    private String email;

    @SerializedName("photoUrl")
    private String photoUrl;

    @SerializedName("phone")
    private String phone;

    /** Backend role: "ADMIN" | "USER". Gates the in-app Broadcast screen. */
    @SerializedName("role")
    private String role;

    /**
     * Subscription tier: "FREE" | "PRO" | "PREMIUM". Added by T3's subscription
     * backend (Phase 3); absent → treat as FREE (see
     * {@link com.group3.lostnfoundapplication.utils.SubscriptionUtils}).
     */
    @SerializedName("subscription_tier")
    private String subscriptionTier;

    /** ISO-8601 timestamp string from the REST API. */
    @SerializedName(value = "created_at", alternate = {"createdAt"})
    private String createdAt;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public User() { /* Required by Gson */ }

    public User(String uid, String displayName, String email) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
    }

    // -------------------------------------------------------------------------
    // Getters & Setters
    // -------------------------------------------------------------------------

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getSubscriptionTier() { return subscriptionTier; }
    public void setSubscriptionTier(String subscriptionTier) { this.subscriptionTier = subscriptionTier; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
