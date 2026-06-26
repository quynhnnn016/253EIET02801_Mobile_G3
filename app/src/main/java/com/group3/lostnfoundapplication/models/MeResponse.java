package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

/**
 * Wrapper for the backend's current-user endpoints {@code GET /api/me} and
 * {@code PATCH /api/me}, which return {@code { message, user: { … } }} rather
 * than a bare {@link User}. The previous app code called {@code GET /users/profile}
 * (a route that does not exist → 404) and expected an unwrapped User.
 */
public class MeResponse {

    @SerializedName("message")
    private String message;

    @SerializedName("user")
    private User user;

    public String getMessage() { return message; }
    public User getUser() { return user; }
}
