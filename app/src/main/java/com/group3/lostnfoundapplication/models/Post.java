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
     * Post type: "LOST" | "FOUND"
     */
    @SerializedName("post_type")
    private String type;

    /**
     * Current status: "open" | "matched" | "claimed" | "closed"
     */
    @SerializedName("status")
    private String status;

    public static class Location {
        @SerializedName("type")
        private String type;
        @SerializedName("coordinates")
        private List<Double> coordinates;
        @SerializedName("address")
        private String address;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public List<Double> getCoordinates() { return coordinates; }
        public void setCoordinates(List<Double> coordinates) { this.coordinates = coordinates; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
    }

    @SerializedName("location")
    private Location location;

    @SerializedName("color")
    private String color;

    @SerializedName("brand")
    private String brand;

    @SerializedName("distinctive_marks")
    private String distinctiveMarks;

    @SerializedName("lost_found_date")
    private String lostFoundDate;

    /** Firebase Storage download URLs for item photos */
    @SerializedName("images")
    private List<String> imageUrls;

    /** UID of the user who created this post */
    @SerializedName("created_by_user_id")
    private String authorId;

    /** Populated User details of the author from backend response */
    @SerializedName("author")
    private User author;

    /** ISO-8601 creation timestamp */
    @SerializedName("created_at")
    private String createdAt;

    /** ISO-8601 last-update timestamp */
    @SerializedName("updated_at")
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

    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }

    public String getLocationAddress() {
        return location != null ? location.getAddress() : null;
    }

    public void setLocationAddress(String address) {
        if (this.location == null) {
            this.location = new Location();
        }
        this.location.setAddress(address);
    }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getDistinctiveMarks() { return distinctiveMarks; }
    public void setDistinctiveMarks(String distinctiveMarks) { this.distinctiveMarks = distinctiveMarks; }

    public String getLostFoundDate() { return lostFoundDate; }
    public void setLostFoundDate(String lostFoundDate) { this.lostFoundDate = lostFoundDate; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }

    public User getAuthor() { return author; }
    public void setAuthor(User author) { this.author = author; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
