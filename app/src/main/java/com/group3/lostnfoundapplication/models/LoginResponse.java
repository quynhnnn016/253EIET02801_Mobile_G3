package com.group3.lostnfoundapplication.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {

    @SerializedName("message")
    private String message;

    // Backend trả về "accessToken" (camelCase)
    @SerializedName(value = "accessToken", alternate = {"access_token"})
    private String accessToken;

    @SerializedName("user")
    private User user;

    public String getMessage() { return message; }
    public String getAccessToken() { return accessToken; }
    public User getUser() { return user; }
}
