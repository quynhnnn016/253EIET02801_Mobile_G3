package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Represents a potential match between a "lost" post and a "found" post.
 * Fields are matched to the backend JSON schema; @SerializedName is applied
 * wherever the Java field name differs from the JSON key.
 */
public class Match {

    /** MongoDB ObjectId string */
    @SerializedName("_id")
    private String id;

    /** ObjectId of the "lost" post */
    @SerializedName("lostPostId")
    private String lostPostId;

    /** ObjectId of the "found" post */
    @SerializedName("foundPostId")
    private String foundPostId;

    /**
     * Similarity / confidence score between 0.0 and 1.0
     * returned by the matching algorithm.
     */
    @SerializedName("score")
    private double score;

    /**
     * Match lifecycle status:
     * "pending" | "accepted" | "rejected" | "completed"
     */
    @SerializedName("status")
    private String status;

    /** UID of the user who initiated or owns the lost post */
    @SerializedName("lostUserId")
    private String lostUserId;

    /** UID of the user who owns the found post */
    @SerializedName("foundUserId")
    private String foundUserId;

    /** ISO-8601 creation timestamp */
    @SerializedName("createdAt")
    private String createdAt;

    /** ISO-8601 last-update timestamp */
    @SerializedName("updatedAt")
    private String updatedAt;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public Match() { /* Required by Firestore & Gson */ }

    // -------------------------------------------------------------------------
    // Getters & Setters
    // -------------------------------------------------------------------------

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLostPostId() { return lostPostId; }
    public void setLostPostId(String lostPostId) { this.lostPostId = lostPostId; }

    public String getFoundPostId() { return foundPostId; }
    public void setFoundPostId(String foundPostId) { this.foundPostId = foundPostId; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLostUserId() { return lostUserId; }
    public void setLostUserId(String lostUserId) { this.lostUserId = lostUserId; }

    public String getFoundUserId() { return foundUserId; }
    public void setFoundUserId(String foundUserId) { this.foundUserId = foundUserId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
