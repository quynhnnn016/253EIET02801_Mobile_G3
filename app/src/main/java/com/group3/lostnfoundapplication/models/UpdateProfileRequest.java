package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for {@code PATCH /users/profile}.
 * Only writable fields are included; email is intentionally excluded
 * (email changes require re-verification on the backend).
 */
public class UpdateProfileRequest {

    @SerializedName("name")
    private String name;

    @SerializedName("phone")
    private String phone;

    public UpdateProfileRequest(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
