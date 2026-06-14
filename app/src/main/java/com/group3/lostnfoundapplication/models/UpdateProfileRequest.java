package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for {@code PATCH /users/profile}.
 * Writable fields: name, phone, photoUrl. Email is intentionally excluded
 * (email changes require re-verification on the backend).
 *
 * <p>{@code photoUrl} holds the Cloudinary URL returned by
 * {@code POST /items/upload-image}; it is omitted from the JSON when null so a
 * plain name/phone edit never clears an existing avatar.</p>
 */
public class UpdateProfileRequest {

    @SerializedName("name")
    private String name;

    @SerializedName("phone")
    private String phone;

    @SerializedName("photoUrl")
    private String photoUrl;

    public UpdateProfileRequest(String name, String phone) {
        this(name, phone, null);
    }

    public UpdateProfileRequest(String name, String phone, String photoUrl) {
        this.name = name;
        this.phone = phone;
        this.photoUrl = photoUrl;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
}
