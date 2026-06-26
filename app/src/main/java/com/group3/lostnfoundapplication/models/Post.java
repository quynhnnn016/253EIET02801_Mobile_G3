package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.JsonAdapter;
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
     * Post type: "LOST" | "FOUND"
     */
    @SerializedName("post_type")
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
     * The post author. The backend's {@code created_by_user_id} key carries two
     * shapes depending on the endpoint: a plain ObjectId <b>string</b>, or a
     * <b>populated user object</b> {@code { _id, name, email, phone }} (e.g. the
     * feed GET /items now populates it). {@link StringOrUserTypeAdapter} folds
     * both into one {@link User} so the list parse never crashes — mapping this
     * key to a plain String made Gson throw the moment it met the object form,
     * which silently dropped the whole feed into demo/mock mode.
     */
    @SerializedName("created_by_user_id")
    @JsonAdapter(StringOrUserTypeAdapter.class)
    private User createdByUser;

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
    @SerializedName("createdAt")
    private String createdAt;

    /** ISO-8601 last-update timestamp ("updatedAt" from Mongoose timestamps). */
    @SerializedName("updatedAt")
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

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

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
        return createdByUser != null ? createdByUser.getUid() : null;
    }
    public void setAuthorId(String authorId) {
        if (createdByUser == null) createdByUser = new User();
        createdByUser.setUid(authorId);
    }

    public User getAuthor() { return author != null ? author : createdByUser; }
    public void setAuthor(User author) { this.author = author; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
