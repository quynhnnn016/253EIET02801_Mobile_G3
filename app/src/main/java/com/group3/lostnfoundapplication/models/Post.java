package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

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
     * Post type: "LOST" | "FOUND". Backend changed the key to `post_type`
     * but we keep `type` as fallback.
     */
    @SerializedName("post_type")
    private String postType;

    @SerializedName("type")
    private String type;

    /**
     * Current status: "open" | "matched" | "claimed" | "closed"
     */
    @SerializedName("status")
    private String status;

    @SerializedName("reject_reason")
    private String rejectReason;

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

    /**
     * The backend stores color / brand / distinctive_marks / lost_found_date
     * INSIDE this metadata object (see PostsService.createPostWithUser), not as
     * top-level keys. The top-level fields below are kept only as a fallback for
     * any endpoint/payload that might still send them flat.
     */
    @SerializedName("metadata")
    private Map<String, Object> metadata;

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

    /**
     * UID of the user who created this post.
     * Backend may return this as a String (ID) or a populated Object.
     */
    @SerializedName("created_by_user_id")
    private Object createdByUserId;

    /** Populated User details of the author (only present on some endpoints) */
    @SerializedName("author")
    private User author;

    /**
     * Display name of the author. The backend's GET /items/:id attaches this as
     * a plain "created_by" string (see PostsService.findOne).
     */
    @SerializedName("created_by")
    private String createdByName;

    /**
     * ISO-8601 creation timestamp. Mongoose's { timestamps: true } emits the key
     * as camelCase "createdAt".
     */
    @SerializedName(value = "createdAt", alternate = {"created_at"})
    private String createdAt;

    /** ISO-8601 last-update timestamp ("updatedAt" from Mongoose timestamps). */
    @SerializedName(value = "updatedAt", alternate = {"updated_at"})
    private String updatedAt;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public Post() { /* Required by Gson */ }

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

    public String getType() { 
        return (postType != null && !postType.isEmpty()) ? postType : type; 
    }
    public void setType(String type) { this.type = type; }
    
    public String getPostType() { return postType; }
    public void setPostType(String postType) { this.postType = postType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }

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

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    /** Reads a string value from metadata, returning null if absent/blank. */
    private String metaString(String key) {
        if (metadata == null) return null;
        Object value = metadata.get(key);
        if (value == null) return null;
        String s = String.valueOf(value).trim();
        return s.isEmpty() || "null".equals(s) ? null : s;
    }

    public String getColor() {
        String meta = metaString("color");
        return meta != null ? meta : color;
    }
    public void setColor(String color) { this.color = color; }

    public String getBrand() {
        String meta = metaString("brand");
        return meta != null ? meta : brand;
    }
    public void setBrand(String brand) { this.brand = brand; }

    public String getDistinctiveMarks() {
        String meta = metaString("distinctive_marks");
        return meta != null ? meta : distinctiveMarks;
    }
    public void setDistinctiveMarks(String distinctiveMarks) { this.distinctiveMarks = distinctiveMarks; }

    public String getLostFoundDate() {
        String meta = metaString("lost_found_date");
        return meta != null ? meta : lostFoundDate;
    }
    public void setLostFoundDate(String lostFoundDate) { this.lostFoundDate = lostFoundDate; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public String getAuthorId() {
        if (createdByUserId instanceof String) {
            return (String) createdByUserId;
        } else if (createdByUserId instanceof Map) {
            // If populated by Mongoose, it's a Map
            Map<?, ?> map = (Map<?, ?>) createdByUserId;
            Object id = map.get("_id");
            if (id == null) id = map.get("id");
            return id != null ? String.valueOf(id) : null;
        }
        return null;
    }

    public void setAuthorId(String authorId) {
        this.createdByUserId = authorId;
    }

    public User getAuthor() {
        if (author != null) return author;
        if (createdByUserId instanceof Map) {
            // Attempt to "pseudo-parse" from the Map if it was populated
            try {
                Map<?, ?> map = (Map<?, ?>) createdByUserId;
                User u = new User();
                Object id = map.get("_id");
                if (id == null) id = map.get("id");
                u.setUid(id != null ? String.valueOf(id) : null);
                u.setDisplayName((String) map.get("name"));
                u.setEmail((String) map.get("email"));
                u.setPhotoUrl((String) map.get("photoUrl"));
                u.setPhone((String) map.get("phone"));
                u.setSubscriptionTier((String) map.get("subscription_tier"));
                return u;
            } catch (Exception ignored) {}
        }
        return null;
    }
    public void setAuthor(User author) { this.author = author; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
