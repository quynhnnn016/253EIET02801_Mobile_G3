package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Represents a lost-or-found item post.
 * Fields are matched to the backend JSON schema; @SerializedName is applied
 * wherever the Java field name differs from the JSON key.
 */
public class Post {

    /** MongoDB ObjectId string */
    @SerializedName("_id")
    private String id;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    /**
     * Category of the item (e.g. "electronics", "clothing", "documents", …)
     */
    @SerializedName("category")
    private String category;

    /**
     * Post type: "lost" | "found"
     */
    @SerializedName("type")
    private String type;

    /**
     * Current status: "open" | "matched" | "claimed" | "closed"
     */
    @SerializedName("status")
    private String status;

    /** Human-readable address or landmark */
    @SerializedName("location")
    private String location;

    /** Firebase Storage download URLs for item photos */
    @SerializedName("imageUrls")
    private List<String> imageUrls;

    /** UID of the user who created this post */
    @SerializedName("authorId")
    private String authorId;

    /** ISO-8601 creation timestamp */
    @SerializedName("createdAt")
    private String createdAt;

    /** ISO-8601 last-update timestamp */
    @SerializedName("updatedAt")
    private String updatedAt;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public Post() { /* Required by Firestore & Gson */ }

    // -------------------------------------------------------------------------
    // Getters & Setters
    // -------------------------------------------------------------------------

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
