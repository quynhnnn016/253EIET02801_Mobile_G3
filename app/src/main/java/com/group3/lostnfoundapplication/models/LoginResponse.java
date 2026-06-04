package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {

    @SerializedName("message")
    private String message;

    @SerializedName(value = "accessToken", alternate = {"access_token"})
    private String accessToken;

    @SerializedName("user")
    private User user;

    public String getMessage() { return message; }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
