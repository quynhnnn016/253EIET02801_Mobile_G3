package com.group3.lostnfoundapplication.models;

import com.google.firebase.Timestamp;
import com.google.gson.annotations.SerializedName;

/**
 * Represents an application user.
 * Fields are matched to the backend JSON schema; @SerializedName is applied
 * wherever the Java field name differs from the JSON key.
 */
public class User {

    /** Firebase Authentication UID / MongoDB _id / auth response id */
    @SerializedName(value = "_id", alternate = {"id"})
    private String uid;

    @SerializedName("name")
    private String displayName;

    @SerializedName("email")
    private String email;

    @SerializedName("photoUrl")
    private String photoUrl;

    @SerializedName("phone")
    private String phone;

    /** ISO-8601 timestamp string from REST API; Timestamp used for Firestore direct access */
    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("fcmToken")
    private String fcmToken;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public User() { /* Required by Firestore & Gson */ }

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

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
}
